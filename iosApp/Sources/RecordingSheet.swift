import AVFoundation
import SwiftUI

/// Native recording sheet (5c-3).
///
/// Self-contained on purpose: records AAC/M4A into a temp file with
/// `AVAudioRecorder` and hands the finished URL back to SwiftUI. The caller
/// forwards it to the shared Kotlin layer (transcription via the selected AI
/// provider, note creation), mirroring Android's `AudioRecorderManager` flow.
struct RecordingSheet: View {
    let onFinish: (URL) -> Void
    let onCancel: () -> Void

    @StateObject private var controller = RecordingController()

    var body: some View {
        VStack(spacing: 24) {
            Image(systemName: "mic.fill")
                .font(.system(size: 44, weight: .semibold))
                .foregroundStyle(controller.isRecording ? Color.red : Color.accentColor)

            Text(controller.timeText)
                .font(.system(size: 44, weight: .bold, design: .rounded))
                .monospacedDigit()

            // Simple level meter driven by AVAudioRecorder metering.
            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    Capsule()
                        .fill(Color.secondary.opacity(0.2))
                    Capsule()
                        .fill(Color.accentColor)
                        .frame(width: max(8, geo.size.width * CGFloat(controller.level)))
                }
            }
            .frame(height: 8)
            .padding(.horizontal, 32)

            if let message = controller.errorMessage {
                Text(message)
                    .font(.footnote)
                    .foregroundStyle(.red)
                    .multilineTextAlignment(.center)
                    .padding(.horizontal, 24)
            }

            HStack(spacing: 16) {
                Button("Cancelar", role: .cancel) {
                    controller.cancel()
                    onCancel()
                }
                .buttonStyle(.bordered)

                Button {
                    controller.toggle()
                } label: {
                    Label(
                        controller.isRecording ? "Detener" : "Grabar",
                        systemImage: controller.isRecording ? "stop.fill" : "record.circle"
                    )
                    .font(.headline)
                    .padding(.horizontal, 8)
                }
                .buttonStyle(.borderedProminent)
                .tint(controller.isRecording ? .red : .accentColor)
                .disabled(controller.isBusy)
            }
            .padding(.bottom, 12)
        }
        .padding(.top, 28)
        .onAppear { controller.prepare() }
        .onDisappear { controller.cancel() }
        // Single-parameter onChange keeps iOS 16 deployment target compatibility.
        .onChange(of: controller.finishedURL) { url in
            if let url {
                onFinish(url)
            }
        }
    }
}

final class RecordingController: NSObject, ObservableObject, AVAudioRecorderDelegate {
    @Published private(set) var isRecording = false
    @Published private(set) var isBusy = false
    @Published private(set) var elapsed: TimeInterval = 0
    @Published private(set) var level: Float = 0
    @Published var errorMessage: String?
    @Published var finishedURL: URL?

    private var recorder: AVAudioRecorder?
    private var timer: Timer?

    var timeText: String {
        let total = Int(elapsed)
        return String(format: "%02d:%02d", total / 60, total % 60)
    }

    func prepare() {
        // Ask for the permission up front so the first tap on Record starts
        // immediately; errors surface only if the user denies it.
        if #available(iOS 17.0, *) {
            AVAudioApplication.requestRecordPermission { _ in }
        } else {
            AVAudioSession.sharedInstance().requestRecordPermission { _ in }
        }
    }

    func toggle() {
        isRecording ? stop() : start()
    }

    func start() {
        guard !isRecording else { return }
        isBusy = true
        errorMessage = nil
        finishedURL = nil

        let session = AVAudioSession.sharedInstance()
        do {
            try session.setCategory(.playAndRecord, mode: .default, options: [.defaultToSpeaker, .allowBluetooth])
            try session.setActive(true)
        } catch {
            isBusy = false
            errorMessage = "No se pudo activar el micrófono: \(error.localizedDescription)"
            return
        }

        let url = FileManager.default.temporaryDirectory
            .appendingPathComponent("obinot-recording-\(UUID().uuidString)")
            .appendingPathExtension("m4a")
        let settings: [String: Any] = [
            AVFormatIDKey: Int(kAudioFormatMPEG4AAC),
            AVSampleRateKey: 44100,
            AVNumberOfChannelsKey: 1,
            AVEncoderAudioQualityKey: AVAudioQuality.high.rawValue
        ]

        do {
            let recorder = try AVAudioRecorder(url: url, settings: settings)
            recorder.delegate = self
            recorder.isMeteringEnabled = true
            guard recorder.record() else {
                isBusy = false
                errorMessage = "No se pudo iniciar la grabación."
                return
            }
            self.recorder = recorder
            elapsed = 0
            isRecording = true
            isBusy = false
            startTimer()
        } catch {
            isBusy = false
            errorMessage = "No se pudo iniciar la grabación: \(error.localizedDescription)"
        }
    }

    func stop() {
        guard let recorder else { return }
        let url = recorder.url
        recorder.stop()
        cleanup()
        if FileManager.default.fileExists(atPath: url.path) {
            finishedURL = url
        } else {
            errorMessage = "La grabación no se guardó."
        }
    }

    func cancel() {
        recorder?.stop()
        if let url = recorder?.url {
            try? FileManager.default.removeItem(at: url)
        }
        cleanup()
    }

    private func cleanup() {
        timer?.invalidate()
        timer = nil
        recorder = nil
        isRecording = false
        isBusy = false
        level = 0
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
    }

    private func startTimer() {
        timer?.invalidate()
        timer = Timer.scheduledTimer(withTimeInterval: 0.05, repeats: true) { [weak self] _ in
            guard let self, let recorder = self.recorder else { return }
            recorder.updateMeters()
            self.elapsed = recorder.currentTime
            let power = recorder.averagePower(forChannel: 0) // dBFS, -160...0
            let normalized = max(0, min(1, (power + 50) / 50))
            self.level = normalized
        }
    }

    func audioRecorderDidFinishRecording(_ recorder: AVAudioRecorder, successfully flag: Bool) {
        // Interruption/recovery path handled by explicit stop()/cancel().
    }
}
