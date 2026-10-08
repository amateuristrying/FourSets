import Foundation

struct ParticleMetadata: Decodable {
    let size: Int
    var height: Int? = nil
    let durations: [Int]
    let posterFrame: Int

    var pixelHeight: Int { height ?? size }
}

struct ParticleAnimation {
    let metadata: ParticleMetadata
    let pixels: [UInt8]

    enum DecodeError: Error { case missingResource, invalidMetadata, invalidRun, incompleteData }

    init(metadata: ParticleMetadata, packed: Data) throws {
        guard metadata.size > 0, metadata.size <= 512,
              metadata.pixelHeight > 0, metadata.pixelHeight <= 512,
              !metadata.durations.isEmpty, metadata.durations.count <= 240,
              metadata.durations.allSatisfy({ $0 > 0 }),
              metadata.durations.indices.contains(metadata.posterFrame) else {
            throw DecodeError.invalidMetadata
        }
        let expected = metadata.size * metadata.pixelHeight * metadata.durations.count
        let input = [UInt8](packed)
        var output = [UInt8](repeating: 0, count: expected)
        var source = 0, destination = 0
        // Identical zero-run format to the website's referenceRunner.ts.
        while source < input.count {
            let token = Int(input[source])
            source += 1
            let count = token < 128 ? token + 1 : token - 127
            guard destination + count <= expected else { throw DecodeError.invalidRun }
            if token >= 128 {
                guard source + count <= input.count else { throw DecodeError.invalidRun }
                output.replaceSubrange(destination..<(destination + count), with: input[source..<(source + count)])
                source += count
            }
            destination += count
        }
        guard destination == expected else { throw DecodeError.incompleteData }
        self.metadata = metadata
        self.pixels = output
    }

    static func load(resource: String = "runner", bundle: Bundle = .main) throws -> ParticleAnimation {
        guard let metadataURL = bundle.url(forResource: resource, withExtension: "json"),
              let dataURL = bundle.url(forResource: resource, withExtension: "bin") else {
            throw DecodeError.missingResource
        }
        let metadata = try JSONDecoder().decode(ParticleMetadata.self, from: Data(contentsOf: metadataURL))
        return try ParticleAnimation(metadata: metadata, packed: Data(contentsOf: dataURL))
    }

    var loopMilliseconds: Int { metadata.durations.reduce(0, +) }

    func frame(at seconds: TimeInterval) -> Int {
        let loop = Double(loopMilliseconds)
        var time = (seconds * 1000).truncatingRemainder(dividingBy: loop)
        if time < 0 { time += loop }
        for (index, duration) in metadata.durations.enumerated() {
            if time < Double(duration) { return index }
            time -= Double(duration)
        }
        return 0
    }
}

/// Stops elapsed time when the intro is covered, the app backgrounds, or the
/// user requests reduced motion. Theme updates do not reset the stride.
struct MotionClock {
    private(set) var elapsed: TimeInterval = 0
    private(set) var startedAt: Date?

    mutating func setRunning(_ running: Bool, now: Date) {
        if running, startedAt == nil {
            startedAt = now
        } else if !running, let start = startedAt {
            elapsed += max(0, now.timeIntervalSince(start))
            startedAt = nil
        }
    }

    func time(at date: Date) -> TimeInterval {
        elapsed + (startedAt.map { max(0, date.timeIntervalSince($0)) } ?? 0)
    }
}
