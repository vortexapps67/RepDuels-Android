import {
  ref,
  set,
  push,
  remove,
  onValue,
  onChildAdded,
  onDisconnect,
  type Unsubscribe,
} from "firebase/database";
import { database } from "../firebase";

export type PeerConnectionState =
  | "new"
  | "connecting"
  | "connected"
  | "disconnected"
  | "failed"
  | "closed";

export interface WebRTCCallbacks {
  onRemoteStream: (stream: MediaStream) => void;
  onConnectionStateChange?: (state: PeerConnectionState) => void;
  onIceConnectionStateChange?: (state: RTCIceConnectionState) => void;
  onError?: (error: Error) => void;
}

export interface WebRTCSession {
  peerConnection: RTCPeerConnection;
  startAsOfferer: () => Promise<void>;
  cleanup: () => Promise<void>;
}

const DEFAULT_ICE_SERVERS: RTCIceServer[] = [
  { urls: "stun:stun.l.google.com:19302" },
  { urls: "stun:stun1.l.google.com:19302" },
];

/**
 * Creates a WebRTC P2P video/audio session using Firebase RTDB signaling
 * under `/duels/{roomId}/signal`.
 */
export function createWebRTCSession(
  roomId: string,
  localUid: string,
  remoteUid: string,
  localStream: MediaStream,
  callbacks: WebRTCCallbacks
): WebRTCSession {
  const pc = new RTCPeerConnection({ iceServers: DEFAULT_ICE_SERVERS });
  const unsubscribes: Unsubscribe[] = [];
  const pendingIceCandidates: RTCIceCandidateInit[] = [];
  let remoteDescriptionSet = false;
  let cleanedUp = false;

  const signalBasePath = `duels/${roomId}/signal`;
  const offerRef = ref(database, `${signalBasePath}/offer`);
  const answerRef = ref(database, `${signalBasePath}/answer`);
  const localCandidatesRef = ref(
    database,
    `${signalBasePath}/candidates/${localUid}`
  );
  const remoteCandidatesRef = ref(
    database,
    `${signalBasePath}/candidates/${remoteUid}`
  );

  // Add local tracks to peer connection
  for (const track of localStream.getTracks()) {
    pc.addTrack(track, localStream);
  }

  // Handle remote tracks
  const remoteStream = new MediaStream();
  pc.ontrack = (event) => {
    for (const track of event.streams[0]?.getTracks() ?? [event.track]) {
      if (!remoteStream.getTracks().some((t) => t.id === track.id)) {
        remoteStream.addTrack(track);
      }
    }
    callbacks.onRemoteStream(remoteStream);
  };

  // Report connection state & quality
  pc.onconnectionstatechange = () => {
    callbacks.onConnectionStateChange?.(pc.connectionState as PeerConnectionState);
  };

  pc.oniceconnectionstatechange = () => {
    callbacks.onIceConnectionStateChange?.(pc.iceConnectionState);
  };

  // Trickle ICE candidates to RTDB
  pc.onicecandidate = (event) => {
    if (event.candidate && !cleanedUp) {
      const candidateNode = push(localCandidatesRef);
      void set(candidateNode, event.candidate.toJSON()).catch((err) => {
        callbacks.onError?.(
          err instanceof Error ? err : new Error("Failed to send ICE candidate")
        );
      });
    }
  };

  // Clean up our ICE candidates on disconnect
  void onDisconnect(localCandidatesRef).remove();

  // Listen for remote ICE candidates
  const unsubRemoteCandidates = onChildAdded(remoteCandidatesRef, (snap) => {
    if (!snap.exists() || cleanedUp) return;
    const candidate = snap.val() as RTCIceCandidateInit;
    if (remoteDescriptionSet) {
      void pc.addIceCandidate(new RTCIceCandidate(candidate)).catch((err) => {
        callbacks.onError?.(
          err instanceof Error ? err : new Error("Failed to add ICE candidate")
        );
      });
    } else {
      pendingIceCandidates.push(candidate);
    }
  });
  unsubscribes.push(unsubRemoteCandidates);

  const flushPendingCandidates = async () => {
    while (pendingIceCandidates.length > 0) {
      const candidate = pendingIceCandidates.shift();
      if (candidate) {
        await pc.addIceCandidate(new RTCIceCandidate(candidate));
      }
    }
  };

  // Listen for incoming offer (callee path)
  const unsubOffer = onValue(offerRef, async (snap) => {
    if (!snap.exists() || cleanedUp) return;
    const data = snap.val() as {
      sdp: string;
      type: RTCSdpType;
      from: string;
    };
    if (!data || data.from === localUid) return;
    if (pc.signalingState !== "stable") return;

    try {
      await pc.setRemoteDescription(
        new RTCSessionDescription({ type: data.type, sdp: data.sdp })
      );
      remoteDescriptionSet = true;
      await flushPendingCandidates();

      const answer = await pc.createAnswer();
      await pc.setLocalDescription(answer);

      await set(answerRef, {
        type: answer.type,
        sdp: answer.sdp,
        from: localUid,
      });
    } catch (err) {
      callbacks.onError?.(
        err instanceof Error ? err : new Error("Failed to handle WebRTC offer")
      );
    }
  });
  unsubscribes.push(unsubOffer);

  // Listen for incoming answer (offerer path)
  const unsubAnswer = onValue(answerRef, async (snap) => {
    if (!snap.exists() || cleanedUp) return;
    const data = snap.val() as {
      sdp: string;
      type: RTCSdpType;
      from: string;
    };
    if (!data || data.from === localUid) return;
    if (pc.signalingState !== "have-local-offer") return;

    try {
      await pc.setRemoteDescription(
        new RTCSessionDescription({ type: data.type, sdp: data.sdp })
      );
      remoteDescriptionSet = true;
      await flushPendingCandidates();
    } catch (err) {
      callbacks.onError?.(
        err instanceof Error ? err : new Error("Failed to handle WebRTC answer")
      );
    }
  });
  unsubscribes.push(unsubAnswer);

  const startAsOfferer = async () => {
    if (cleanedUp) return;
    const offer = await pc.createOffer({
      offerToReceiveAudio: true,
      offerToReceiveVideo: true,
    });
    await pc.setLocalDescription(offer);
    await set(offerRef, {
      type: offer.type,
      sdp: offer.sdp,
      from: localUid,
    });
  };

  const cleanup = async () => {
    if (cleanedUp) return;
    cleanedUp = true;
    for (const unsub of unsubscribes) {
      unsub();
    }
    pc.onicecandidate = null;
    pc.ontrack = null;
    pc.onconnectionstatechange = null;
    pc.oniceconnectionstatechange = null;
    pc.close();

    await onDisconnect(localCandidatesRef).cancel();
    await remove(localCandidatesRef).catch(() => undefined);
  };

  return {
    peerConnection: pc,
    startAsOfferer,
    cleanup,
  };
}
