import SwiftUI
import MetalKit

struct AnatomyMetalView: UIViewRepresentable {
    var yaw: Double
    var isActive: Bool
    var dark: Bool
    var activity: TrainingMap?
    var onSelect: (MuscleSelection) -> Void = { _ in }
    var onReset: () -> Void = {}

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context: Context) -> MTKView {
        let view = MTKView(frame: .zero, device: MTLCreateSystemDefaultDevice())
        view.isOpaque = false
        view.backgroundColor = .clear
        view.clearColor = MTLClearColorMake(0, 0, 0, 0)
        view.colorPixelFormat = .bgra8Unorm
        view.depthStencilPixelFormat = .depth32Float
        view.preferredFramesPerSecond = 60
        view.enableSetNeedsDisplay = true
        view.isPaused = true
        view.isAccessibilityElement = false
        view.isUserInteractionEnabled = true
        let tap = UITapGestureRecognizer(target: context.coordinator, action: #selector(Coordinator.tap(_:)))
        let reset = UITapGestureRecognizer(target: context.coordinator, action: #selector(Coordinator.reset(_:)))
        reset.numberOfTapsRequired = 2
        tap.require(toFail: reset)
        view.addGestureRecognizer(tap)
        view.addGestureRecognizer(reset)
        if let device = view.device {
            do {
                let renderer = try AnatomyRenderer(device: device)
                context.coordinator.renderer = renderer
                view.delegate = renderer
            } catch {
                assertionFailure("Anatomy renderer failed to load: \(error)")
            }
        }
        updateUIView(view, context: context)
        return view
    }

    func updateUIView(_ view: MTKView, context: Context) {
        let renderer = context.coordinator.renderer
        renderer?.yaw = Float(yaw)
        renderer?.dark = dark
        renderer?.activity = activity
        context.coordinator.onSelect = onSelect
        context.coordinator.onReset = onReset
        context.coordinator.enabled = isActive
        if isActive { view.setNeedsDisplay() }
    }

    static func dismantleUIView(_ view: MTKView, coordinator: Coordinator) {
        view.isPaused = true
        view.delegate = nil
        coordinator.renderer = nil
    }

    final class Coordinator: NSObject {
        var renderer: AnatomyRenderer?
        var onSelect: (MuscleSelection) -> Void = { _ in }
        var onReset: () -> Void = {}
        var enabled = true

        @objc func tap(_ gesture: UITapGestureRecognizer) {
            guard enabled, let view = gesture.view, let renderer,
                  let point = try? renderer.surfacePoint(at: gesture.location(in: view), size: view.bounds.size),
                  let muscle = MuscleRegion.at(point) else { return }
            onSelect(MuscleSelection(muscle: muscle, point: point, yaw: renderer.yaw))
        }
        @objc func reset(_ gesture: UITapGestureRecognizer) {
            if enabled { onReset() }
        }
    }
}

/// The supplied sculpt is a solid, depth-tested surface. Draw only when rotation,
/// appearance or size changes; an idle home screen does not run a display loop.
final class AnatomyRenderer: NSObject, MTKViewDelegate {
    private static let shaderLibrary: Result<MTLLibrary, Error> = Result {
        guard let device = MTLCreateSystemDefaultDevice(),
              let url = Bundle.main.url(forResource: "AnatomyShaders.metal", withExtension: "txt") else {
            throw RendererError.unavailable
        }
        return try device.makeLibrary(source: String(contentsOf: url, encoding: .utf8), options: nil)
    }
    var yaw: Float = 0
    var dark = true
    var activity: TrainingMap?
    private let device: MTLDevice
    private let queue: MTLCommandQueue
    private let surfacePipeline: MTLRenderPipelineState
    private let writeDepth: MTLDepthStencilState
    private let vertices: MTLBuffer
    private let regions: MTLBuffer
    private let curvature: MTLBuffer
    private let indices: MTLBuffer
    private let indexCount: Int
    private let radius: Float
    private let pickPipeline: MTLRenderPipelineState
    private let pickTexture: MTLTexture
    private let pickDepth: MTLTexture

    enum RendererError: Error { case unavailable, invalidAsset, allocationFailed }

    private struct Uniforms {
        var viewport: SIMD4<Float>
        var orientation: SIMD4<Float>
    }

    init(device: MTLDevice) throws {
        self.device = device
        let library = try Self.shaderLibrary.get()
        guard let queue = device.makeCommandQueue(),
              let vertex = library.makeFunction(name: "bodyVertex"),
              let fragment = library.makeFunction(name: "bodyFragment") else { throw RendererError.unavailable }
        self.queue = queue
        let descriptor = MTLRenderPipelineDescriptor()
        descriptor.vertexFunction = vertex
        descriptor.fragmentFunction = fragment
        descriptor.depthAttachmentPixelFormat = .depth32Float
        descriptor.colorAttachments[0].pixelFormat = .bgra8Unorm
        surfacePipeline = try device.makeRenderPipelineState(descriptor: descriptor)
        descriptor.vertexFunction = library.makeFunction(name: "pickVertex")
        descriptor.fragmentFunction = library.makeFunction(name: "pickFragment")
        descriptor.colorAttachments[0].pixelFormat = .rgba32Float
        pickPipeline = try device.makeRenderPipelineState(descriptor: descriptor)
        let pickDescriptor = MTLTextureDescriptor.texture2DDescriptor(pixelFormat: .rgba32Float, width: 1, height: 1, mipmapped: false)
        pickDescriptor.usage = [.renderTarget]
        pickDescriptor.storageMode = .shared
        guard let pickTexture = device.makeTexture(descriptor: pickDescriptor) else { throw RendererError.allocationFailed }
        self.pickTexture = pickTexture
        pickDescriptor.pixelFormat = .depth32Float
        pickDescriptor.storageMode = .private
        guard let pickDepth = device.makeTexture(descriptor: pickDescriptor) else { throw RendererError.allocationFailed }
        self.pickDepth = pickDepth
        let depthState = MTLDepthStencilDescriptor()
        depthState.depthCompareFunction = .less
        depthState.isDepthWriteEnabled = true
        guard let depth = device.makeDepthStencilState(descriptor: depthState) else { throw RendererError.unavailable }
        writeDepth = depth
        let model = try BodyModel.shared.get()
        func buffer(_ data: Data) throws -> MTLBuffer {
            try data.withUnsafeBytes { raw in
                guard let base = raw.baseAddress,
                      let buffer = device.makeBuffer(bytes: base, length: data.count, options: .storageModeShared) else {
                    throw RendererError.allocationFailed
                }
                return buffer
            }
        }
        vertices = try buffer(model.vertices)
        let regionValues: [Float] = model.vertices.withUnsafeBytes { raw in
            stride(from: 0, to: raw.count, by: 24).map { offset in
                let p = SIMD3(raw.loadUnaligned(fromByteOffset: offset, as: Float.self),
                              raw.loadUnaligned(fromByteOffset: offset + 4, as: Float.self),
                              raw.loadUnaligned(fromByteOffset: offset + 8, as: Float.self))
                return MuscleRegion.at(p).flatMap { muscle in MuscleRegion.allCases.firstIndex(of: muscle) }.map(Float.init) ?? -1
            }
        }
        regions = try buffer(regionValues.withUnsafeBytes { Data($0) })
        let curvatureValues = BodyShading.shared ?? [SIMD2<Float>](repeating: .zero, count: model.vertexCount)
        curvature = try buffer(curvatureValues.withUnsafeBytes { Data($0) })
        indices = try buffer(model.indices)
        indexCount = model.indexCount
        radius = model.radius
        super.init()
    }

    func mtkView(_ view: MTKView, drawableSizeWillChange size: CGSize) {
        view.setNeedsDisplay()
    }

    func draw(in view: MTKView) {
        guard view.drawableSize.width > 0, view.drawableSize.height > 0,
              let drawable = view.currentDrawable, let pass = view.currentRenderPassDescriptor,
              let command = queue.makeCommandBuffer() else { return }
        encode(pass: pass, command: command, size: view.drawableSize)
        command.present(drawable)
        command.commit()
    }

    /// Runs only on a tap. No continuous readbacks, ray-marching or per-frame
    /// CPU mesh work. Depth testing prevents selecting a muscle through the body.
    func surfacePoint(at point: CGPoint, size: CGSize) throws -> SIMD3<Float>? {
        guard size.width > 0, size.height > 0,
              CGRect(origin: .zero, size: size).contains(point),
              let command = queue.makeCommandBuffer() else { return nil }
        let pass = MTLRenderPassDescriptor()
        pass.colorAttachments[0].texture = pickTexture
        pass.colorAttachments[0].loadAction = .clear
        pass.colorAttachments[0].storeAction = .store
        pass.colorAttachments[0].clearColor = MTLClearColorMake(0, 0, 0, 0)
        pass.depthAttachment.texture = pickDepth
        pass.depthAttachment.loadAction = .clear
        pass.depthAttachment.storeAction = .dontCare
        pass.depthAttachment.clearDepth = 1
        guard let encoder = command.makeRenderCommandEncoder(descriptor: pass) else { return nil }
        var uniforms = Uniforms(viewport: SIMD4(Float(size.width), Float(size.height),
                                                Float(BodyProjection.scale(size: size, radius: radius)), dark ? 1 : 0),
                                orientation: SIMD4(cos(yaw), sin(yaw), 0, 0))
        var sample = SIMD2(Float(point.x / size.width * 2 - 1), Float(1 - point.y / size.height * 2))
        encoder.setRenderPipelineState(pickPipeline)
        encoder.setDepthStencilState(writeDepth)
        encoder.setCullMode(.none)
        encoder.setVertexBuffer(vertices, offset: 0, index: 0)
        encoder.setVertexBytes(&uniforms, length: MemoryLayout<Uniforms>.stride, index: 1)
        encoder.setVertexBytes(&sample, length: MemoryLayout<SIMD2<Float>>.stride, index: 2)
        encoder.drawIndexedPrimitives(type: .triangle, indexCount: indexCount, indexType: .uint32,
                                      indexBuffer: indices, indexBufferOffset: 0)
        encoder.endEncoding()
        command.commit()
        command.waitUntilCompleted()
        if let error = command.error { throw error }
        var pixel = SIMD4<Float>(repeating: 0)
        pickTexture.getBytes(&pixel, bytesPerRow: 16, from: MTLRegionMake2D(0, 0, 1, 1), mipmapLevel: 0)
        return pixel.w > 0.5 ? SIMD3(pixel.x, pixel.y, pixel.z) : nil
    }

    private func encode(pass: MTLRenderPassDescriptor, command: MTLCommandBuffer, size: CGSize) {
        guard let encoder = command.makeRenderCommandEncoder(descriptor: pass) else { return }
        let width = Float(size.width), height = Float(size.height)
        var uniforms = Uniforms(viewport: SIMD4(width, height, min(height * 0.90, width / (radius * 2 + 0.04)), dark ? 1 : 0),
                                orientation: SIMD4(cos(yaw), sin(yaw), activity == nil ? 0 : 1, radius))
        var levels = activity ?? TrainingMap.empty
        encoder.setVertexBuffer(regions, offset: 0, index: 2)
        encoder.setVertexBuffer(curvature, offset: 0, index: 4)
        encoder.setVertexBytes(&levels, length: MemoryLayout<TrainingMap>.stride, index: 3)
        encoder.setVertexBytes(&uniforms, length: MemoryLayout<Uniforms>.stride, index: 1)
        encoder.setFragmentBytes(&uniforms, length: MemoryLayout<Uniforms>.stride, index: 1)
        encoder.setCullMode(.none)
        encoder.setRenderPipelineState(surfacePipeline)
        encoder.setDepthStencilState(writeDepth)
        encoder.setVertexBuffer(vertices, offset: 0, index: 0)
        encoder.drawIndexedPrimitives(type: .triangle, indexCount: indexCount, indexType: .uint32,
                                      indexBuffer: indices, indexBufferOffset: 0)
        encoder.endEncoding()
    }

    #if DEBUG
    /// Renders the production pipelines offscreen for angle/theme regression
    /// checks. Readback happens only in tests, never in the live animation loop.
    func snapshot(size: CGSize) throws -> (image: UIImage, gpuSeconds: Double) {
        let width = Int(size.width), height = Int(size.height)
        let descriptor = MTLTextureDescriptor.texture2DDescriptor(pixelFormat: .bgra8Unorm,
                                                                  width: width, height: height, mipmapped: false)
        descriptor.usage = [.renderTarget, .shaderRead]
        descriptor.storageMode = .shared
        guard let texture = device.makeTexture(descriptor: descriptor) else { throw RendererError.allocationFailed }
        descriptor.pixelFormat = .depth32Float
        descriptor.storageMode = .private
        guard let depth = device.makeTexture(descriptor: descriptor), let command = queue.makeCommandBuffer() else {
            throw RendererError.allocationFailed
        }
        let pass = MTLRenderPassDescriptor()
        pass.colorAttachments[0].texture = texture
        pass.colorAttachments[0].loadAction = .clear
        pass.colorAttachments[0].storeAction = .store
        pass.colorAttachments[0].clearColor = dark ? MTLClearColorMake(5 / 255, 5 / 255, 5 / 255, 1) : MTLClearColorMake(1, 1, 1, 1)
        pass.depthAttachment.texture = depth
        pass.depthAttachment.loadAction = .clear
        pass.depthAttachment.storeAction = .dontCare
        pass.depthAttachment.clearDepth = 1
        encode(pass: pass, command: command, size: size)
        command.commit()
        command.waitUntilCompleted()
        if let error = command.error { throw error }
        var bytes = [UInt8](repeating: 0, count: width * height * 4)
        texture.getBytes(&bytes, bytesPerRow: width * 4, from: MTLRegionMake2D(0, 0, width, height), mipmapLevel: 0)
        guard let provider = CGDataProvider(data: Data(bytes) as CFData),
              let image = CGImage(width: width, height: height, bitsPerComponent: 8, bitsPerPixel: 32,
                                  bytesPerRow: width * 4, space: CGColorSpaceCreateDeviceRGB(),
                                  bitmapInfo: CGBitmapInfo(rawValue: CGImageAlphaInfo.premultipliedFirst.rawValue)
                                    .union(.byteOrder32Little), provider: provider, decode: nil,
                                  shouldInterpolate: false, intent: .defaultIntent) else { throw RendererError.allocationFailed }
        return (UIImage(cgImage: image), command.gpuEndTime - command.gpuStartTime)
    }
    #endif
}
