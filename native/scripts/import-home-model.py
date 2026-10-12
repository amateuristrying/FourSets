"""Bake the supplied static GLB into the native home model, without a runtime importer.
Usage: python3 import-home-model.py path/to/muscular_male_posed.glb
Build-only dependencies: numpy and fast-simplification==0.1.13.
The source file is never modified. glTF transforms follow the Khronos 2.0 spec.
"""
from pathlib import Path
import hashlib, json, struct, sys
import numpy as np
import fast_simplification

root = Path(__file__).resolve().parents[1]
source = Path(sys.argv[1])
raw = source.read_bytes()
magic, version, length = struct.unpack_from('<4sII', raw)
assert magic == b'glTF' and version == 2 and length == len(raw)
chunks = {}
cursor = 12
while cursor < len(raw):
    size, kind = struct.unpack_from('<II', raw, cursor)
    chunks[kind] = raw[cursor+8:cursor+8+size]
    cursor += size + 8
gltf = json.loads(chunks[0x4e4f534a])
binary = chunks[0x004e4942]
assert not gltf.get('extensionsRequired') and not gltf.get('skins') and not gltf.get('animations')

def accessor(index):
    item = gltf['accessors'][index]
    assert not item.get('sparse') and not item.get('normalized')
    view = gltf['bufferViews'][item['bufferView']]
    assert view['buffer'] == 0
    dtype = np.dtype({5126:'<f4',5125:'<u4',5123:'<u2',5121:'u1'}[item['componentType']])
    width = {'VEC3':3,'SCALAR':1}[item['type']]
    offset = view.get('byteOffset',0) + item.get('byteOffset',0)
    stride = view.get('byteStride', dtype.itemsize*width)
    return np.ndarray((item['count'],width), dtype=dtype, buffer=binary,
                      offset=offset, strides=(stride,dtype.itemsize)).copy()

parts, triangles = [], []
def visit(index, parent):
    node = gltf['nodes'][index]
    if 'matrix' in node:
        local = np.array(node['matrix']).reshape((4,4), order='F')
    else:
        x,y,z,w = node.get('rotation',[0,0,0,1])
        rotation = np.array([[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],
                             [2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],
                             [2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]])
        local = np.eye(4)
        local[:3,:3] = rotation @ np.diag(node.get('scale',[1,1,1]))
        local[:3,3] = node.get('translation',[0,0,0])
    world = parent @ local
    if 'mesh' in node:
        for primitive in gltf['meshes'][node['mesh']]['primitives']:
            assert primitive.get('mode',4) == 4 and not primitive.get('targets')
            p = accessor(primitive['attributes']['POSITION']).astype(np.float64)
            p = p @ world[:3,:3].T + world[:3,3]
            f = accessor(primitive['indices']).astype(np.int32).reshape(-1,3)
            if np.linalg.det(world[:3,:3]) < 0: f = f[:,[0,2,1]]
            triangles.append(f+sum(len(part) for part in parts))
            parts.append(p)
    for child in node.get('children',[]): visit(child,world)
for node in gltf['scenes'][gltf.get('scene',0)]['nodes']: visit(node,np.eye(4))
p, f = np.concatenate(parts), np.concatenate(triangles)
source_vertices, source_triangles = len(p),len(f)
low,high = p.min(0),p.max(0)
p -= [(low[0]+high[0])/2,low[1],0]
p /= high[1]-low[1]
# Keep the Y axis through the torso, not the extended foot in this posed sculpt.
torso = p[(p[:,1]>.55)&(p[:,1]<.78)&(abs(p[:,0])<.075)]
p[:,2] -= (np.percentile(torso[:,2],3)+np.percentile(torso[:,2],97))/2
# Weld the exporter-created primitive boundaries before decimation.
p, inverse = np.unique(np.round(p,8),axis=0,return_inverse=True)
f = inverse[f].astype(np.int32)
f = f[(f[:,0]!=f[:,1])&(f[:,1]!=f[:,2])&(f[:,2]!=f[:,0])]
print(f'Source: {source_vertices:,} vertices / {source_triangles:,} triangles; welded: {len(p):,}',flush=True)
p,f = fast_simplification.simplify(p,f,target_count=180000,agg=5)
# Angle-weighted normals avoid large simplified triangles dominating their
# smaller neighbours at muscle boundaries. Positions retain the sculpt.
tri=p[f]
cross=np.cross(tri[:,1]-tri[:,0],tri[:,2]-tri[:,0])
face_normals=cross/np.maximum(np.linalg.norm(cross,axis=1,keepdims=True),1e-12)
normals=np.zeros_like(p)
for column in range(3):
    a=tri[:,(column+1)%3]-tri[:,column]
    b=tri[:,(column+2)%3]-tri[:,column]
    a/=np.maximum(np.linalg.norm(a,axis=1,keepdims=True),1e-12)
    b/=np.maximum(np.linalg.norm(b,axis=1,keepdims=True),1e-12)
    angles=np.arccos(np.clip((a*b).sum(1),-1,1))
    np.add.at(normals,f[:,column],face_normals*angles[:,None])
normals/=np.maximum(np.linalg.norm(normals,axis=1,keepdims=True),1e-10)
# Relax only the normal field over shared edges; do not soften the actual muscle
# surface. QEM's uneven triangle sizes otherwise leave small specular pinches.
edges=np.unique(np.sort(np.concatenate((f[:,[0,1]],f[:,[1,2]],f[:,[2,0]])),axis=1),axis=0)
for _ in range(12):
    sums=normals.copy()*2
    weights=np.full((len(p),1),2.0)
    for a,b in [(0,1),(1,0)]:
        aligned=np.maximum((normals[edges[:,a]]*normals[edges[:,b]]).sum(1),0)**4
        np.add.at(sums,edges[:,a],normals[edges[:,b]]*aligned[:,None])
        np.add.at(weights,edges[:,a],aligned[:,None])
    normals=sums/weights
    normals/=np.maximum(np.linalg.norm(normals,axis=1,keepdims=True),1e-10)
valid=np.linalg.norm(normals,axis=1)>.5
if not valid.all():
    f=f[valid[f].all(axis=1)]
    used,inverse=np.unique(f,return_inverse=True)
    p,normals,f=p[used],normals[used],inverse.reshape(-1,3)
# Reground after simplification; preserve uniform scale and the supplied pose.
p[:,1]-=p[:,1].min()
p/=p[:,1].max()
radius=float(np.hypot(p[:,0],p[:,2]).max())
vertices=np.column_stack((p,normals)).astype('<f4')
indices=f.astype('<u4')
assert np.isfinite(vertices).all() and indices.max()<len(vertices)
resources=root/'FourSets'/'Resources'
asset=b'FSB3'+struct.pack('<IIf',len(vertices),indices.size,radius)+vertices.tobytes()+indices.tobytes()
(resources/'home-body.bin').write_bytes(asset)
extras=gltf['asset'].get('extras',{})
changes='Scene transforms baked; uniformly normalized and grounded; primitive seams welded; simplified to 180,000 triangles; angle-weighted surface normals rebuilt and smoothed across shared edges. App materials adapted for dark/light themes.'
metadata={'sourceFile':source.name,'sourceSHA256':hashlib.sha256(raw).hexdigest(),'author':extras.get('author'),
          'title':extras.get('title'),'source':extras.get('source'),'license':extras.get('license'),
          'sourceVertexCount':source_vertices,'sourceTriangleCount':source_triangles,
          'vertexCount':len(vertices),'triangleCount':len(f),'radius':radius,'byteCount':len(asset),
          'format':'FSB3; little-endian uint32 vertexCount,indexCount; float32 radius; packed float32 position/normal; uint32 indices',
          'changes':changes,'simplifier':'fast-simplification 0.1.13, build time only',
          'generatorSHA256':hashlib.sha256(Path(__file__).read_bytes()).hexdigest()}
(resources/'home-body-source.json').write_text(json.dumps(metadata,indent=2)+'\n')
(resources/'Home-Model-Credits.txt').write_text(f"{extras.get('title')} by {extras.get('author')}\n{extras.get('source')}\nLicensed under {extras.get('license')}\n\nFourSets modifications: {changes}\nOriginal user-supplied GLB is unchanged.\n")
# Also keep a standard, portable GLB of the optimized model outside the app bundle.
buff=vertices.tobytes()+indices.tobytes()
out={'asset':{'version':'2.0','generator':'FourSets offline model importer','extras':{**extras,'modifications':changes}},
     'scene':0,'scenes':[{'nodes':[0]}],'nodes':[{'mesh':0,'name':'Muscular male posed'}],
     'meshes':[{'primitives':[{'attributes':{'POSITION':0,'NORMAL':1},'indices':2,'material':0}]}],
     'materials':[{'name':'FourSets neutral sculpt','pbrMetallicRoughness':{'baseColorFactor':[.35,.36,.33,1],'metallicFactor':.1,'roughnessFactor':.62}}],
     'buffers':[{'byteLength':len(buff)}],
     'bufferViews':[{'buffer':0,'byteOffset':0,'byteLength':vertices.nbytes,'byteStride':24,'target':34962},
                    {'buffer':0,'byteOffset':vertices.nbytes,'byteLength':indices.nbytes,'target':34963}],
     'accessors':[{'bufferView':0,'componentType':5126,'count':len(vertices),'type':'VEC3','min':p.min(0).tolist(),'max':p.max(0).tolist()},
                  {'bufferView':0,'byteOffset':12,'componentType':5126,'count':len(vertices),'type':'VEC3'},
                  {'bufferView':1,'componentType':5125,'count':indices.size,'type':'SCALAR'}]}
j=json.dumps(out,separators=(',',':')).encode();j+=b' '*((-len(j))%4)
buff+=b'\0'*((-len(buff))%4)
glb=struct.pack('<4sII',b'glTF',2,12+8+len(j)+8+len(buff))+struct.pack('<II',len(j),0x4e4f534a)+j+struct.pack('<II',len(buff),0x004e4942)+buff
(root/'Models'/'muscular-male.optimized.glb').write_bytes(glb)
print(f'Optimized: {len(p):,} vertices / {len(f):,} triangles; {len(asset)/1e6:.2f} MB; radius {radius:.4f}',flush=True)
