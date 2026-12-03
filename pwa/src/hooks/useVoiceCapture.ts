import { useCallback, useEffect, useRef, useState } from 'react';

interface SpeechRecognitionEventLike {
  results: {
    length: number;
    [index: number]: {
      isFinal: boolean;
      [altIndex: number]: { transcript: string };
    };
  };
}

interface SpeechRecognitionLike {
  continuous: boolean;
  interimResults: boolean;
  lang: string;
  onresult: ((event: SpeechRecognitionEventLike) => void) | null;
  onerror: ((event: { error: string }) => void) | null;
  onend: (() => void) | null;
  start: () => void;
  stop: () => void;
}

export function useVoiceCapture(onTranscriptUpdate: (text: string) => void) {
  const [isRecording, setIsRecording] = useState(false);
  const [elapsedSeconds, setElapsedSeconds] = useState(0);
  const [amplitudes, setAmplitudes] = useState<number[]>(Array(28).fill(0.14));
  const [voiceError, setVoiceError] = useState<string | null>(null);

  const recognitionRef = useRef<SpeechRecognitionLike | null>(null);
  const mediaStreamRef = useRef<MediaStream | null>(null);
  const audioCtxRef = useRef<AudioContext | null>(null);
  const rafRef = useRef<number | null>(null);
  const timerRef = useRef<number | null>(null);
  const baseTranscriptRef = useRef<string>('');

  const stop = useCallback(() => {
    setIsRecording(false);
    if (recognitionRef.current) {
      try {
        recognitionRef.current.stop();
      } catch {
        // Ignore stop errors if already stopped
      }
      recognitionRef.current = null;
    }
    if (timerRef.current !== null) {
      window.clearInterval(timerRef.current);
      timerRef.current = null;
    }
    if (rafRef.current !== null) {
      window.cancelAnimationFrame(rafRef.current);
      rafRef.current = null;
    }
    if (mediaStreamRef.current) {
      mediaStreamRef.current.getTracks().forEach((t) => t.stop());
      mediaStreamRef.current = null;
    }
    if (audioCtxRef.current) {
      audioCtxRef.current.close().catch(() => {});
      audioCtxRef.current = null;
    }
    setAmplitudes(Array(28).fill(0.14));
  }, []);

  useEffect(() => {
    return () => stop();
  }, [stop]);

  const start = useCallback(
    async (existingTranscript: string) => {
      setVoiceError(null);
      baseTranscriptRef.current = existingTranscript.trim();
      setElapsedSeconds(0);
      setIsRecording(true);

      timerRef.current = window.setInterval(() => {
        setElapsedSeconds((s) => s + 1);
      }, 1000);

      // Live microphone waveform via Web Audio API if available
      if (navigator.mediaDevices?.getUserMedia) {
        try {
          const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
          mediaStreamRef.current = stream;
          const AudioContextCtor = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
          const ctx = new AudioContextCtor();
          audioCtxRef.current = ctx;
          const source = ctx.createMediaStreamSource(stream);
          const analyser = ctx.createAnalyser();
          analyser.fftSize = 64;
          source.connect(analyser);
          const data = new Uint8Array(analyser.frequencyBinCount);

          const sample = () => {
            analyser.getByteFrequencyData(data);
            const avg = data.reduce((sum, v) => sum + v, 0) / data.length;
            const norm = Math.max(0.14, Math.min(1, avg / 95));
            setAmplitudes((prev) => [...prev.slice(1), norm]);
            rafRef.current = window.requestAnimationFrame(sample);
          };
          rafRef.current = window.requestAnimationFrame(sample);
        } catch {
          // Continue with speech recognition or gentle animated fallback
          const fallbackLoop = () => {
            setAmplitudes((prev) => [...prev.slice(1), 0.18 + Math.random() * 0.55]);
            rafRef.current = window.requestAnimationFrame(fallbackLoop);
          };
          rafRef.current = window.requestAnimationFrame(fallbackLoop);
        }
      }

      // Live browser speech-to-text dictation via Web Speech API
      const win = window as unknown as {
        SpeechRecognition?: new () => SpeechRecognitionLike;
        webkitSpeechRecognition?: new () => SpeechRecognitionLike;
      };
      const SpeechRecognitionCtor = win.SpeechRecognition || win.webkitSpeechRecognition;

      if (SpeechRecognitionCtor) {
        try {
          const recognition = new SpeechRecognitionCtor();
          recognition.continuous = true;
          recognition.interimResults = true;
          recognition.lang = 'en-GB';

          recognition.onresult = (event) => {
            let spoken = '';
            for (let i = 0; i < event.results.length; i++) {
              spoken += event.results[i][0].transcript;
            }
            const combined = [baseTranscriptRef.current, spoken.trim()].filter(Boolean).join(' ');
            onTranscriptUpdate(combined);
          };

          recognition.onerror = (event) => {
            if (event.error !== 'no-speech' && event.error !== 'aborted') {
              setVoiceError(`Speech recognition notice: ${event.error}. You can continue typing notes below.`);
            }
          };

          recognitionRef.current = recognition;
          recognition.start();
        } catch {
          setVoiceError('Live dictation unavailable in this browser. Type your notes below or load a sample voice transcript.');
        }
      } else {
        setVoiceError('Web Speech API is not supported in this browser. Use manual dictation or sample transcripts below.');
      }
    },
    [onTranscriptUpdate]
  );

  return {
    isRecording,
    elapsedSeconds,
    amplitudes,
    voiceError,
    start,
    stop,
  };
}
