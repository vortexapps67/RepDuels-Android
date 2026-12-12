package com.repduels.app.multiplayer

import android.content.Context
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.repduels.app.data.FirebaseRepository
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.VideoTrack

class WebRTCManager(
    private val context: Context,
    private val roomId: String,
    private val localUid: String,
    private val remoteUid: String,
    private val onRemoteVideoTrack: ((VideoTrack) -> Unit)? = null
) {

    private val signalRef = FirebaseRepository.database
        .getReference("duels")
        .child(roomId)
        .child("signal")

    private var eglBase: EglBase? = null
    private var factory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var signalListener: ChildEventListener? = null

    fun initialize() {
        eglBase = EglBase.create()
        val initOptions = PeerConnectionFactory.InitializationOptions.builder(context)
            .createInitializationOptions()
        PeerConnectionFactory.initialize(initOptions)

        val eglContext = eglBase!!.eglBaseContext
        factory = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglContext))
            .createPeerConnectionFactory()

        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer()
        )
        val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
        }

        peerConnection = factory?.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
            override fun onIceCandidate(candidate: IceCandidate) {
                val payload = mapOf(
                    "type" to "ice",
                    "from" to localUid,
                    "sdpMid" to candidate.sdpMid,
                    "sdpMLineIndex" to candidate.sdpMLineIndex,
                    "candidate" to candidate.sdp
                )
                signalRef.child(remoteUid).push().setValue(payload)
            }

            override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) {
                val track = receiver?.track() as? VideoTrack ?: return
                onRemoteVideoTrack?.invoke(track)
            }

            override fun onSignalingChange(newState: PeerConnection.SignalingState?) {}
            override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {}
            override fun onIceConnectionReceivingChange(receiving: Boolean) {}
            override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) {}
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
            override fun onAddStream(stream: MediaStream?) {}
            override fun onRemoveStream(stream: MediaStream?) {}
            override fun onDataChannel(dataChannel: DataChannel?) {}
            override fun onRenegotiationNeeded() {}
        })

        listenForSignals()
    }

    fun createOffer() {
        val pc = peerConnection ?: return
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription) {
                pc.setLocalDescription(SimpleSdpObserver(), desc)
                val payload = mapOf(
                    "type" to "offer",
                    "from" to localUid,
                    "sdp" to desc.description
                )
                signalRef.child(remoteUid).push().setValue(payload)
            }
        }, MediaConstraints())
    }

    private fun listenForSignals() {
        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val type = snapshot.child("type").getValue(String::class.java) ?: return
                val pc = peerConnection ?: return
                when (type) {
                    "offer" -> {
                        val sdp = snapshot.child("sdp").getValue(String::class.java) ?: return
                        pc.setRemoteDescription(
                            SimpleSdpObserver(),
                            SessionDescription(SessionDescription.Type.OFFER, sdp)
                        )
                        pc.createAnswer(object : SimpleSdpObserver() {
                            override fun onCreateSuccess(desc: SessionDescription) {
                                pc.setLocalDescription(SimpleSdpObserver(), desc)
                                val payload = mapOf(
                                    "type" to "answer",
                                    "from" to localUid,
                                    "sdp" to desc.description
                                )
                                signalRef.child(remoteUid).push().setValue(payload)
                            }
                        }, MediaConstraints())
                    }
                    "answer" -> {
                        val sdp = snapshot.child("sdp").getValue(String::class.java) ?: return
                        pc.setRemoteDescription(
                            SimpleSdpObserver(),
                            SessionDescription(SessionDescription.Type.ANSWER, sdp)
                        )
                    }
                    "ice" -> {
                        val sdpMid = snapshot.child("sdpMid").getValue(String::class.java) ?: return
                        val sdpMLineIndex = snapshot.child("sdpMLineIndex").getValue(Int::class.java) ?: return
                        val candidate = snapshot.child("candidate").getValue(String::class.java) ?: return
                        pc.addIceCandidate(IceCandidate(sdpMid, sdpMLineIndex, candidate))
                    }
                }
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onChildRemoved(snapshot: DataSnapshot) {}
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onCancelled(error: DatabaseError) {}
        }
        signalListener = listener
        signalRef.child(localUid).addChildEventListener(listener)
    }

    fun dispose() {
        signalListener?.let { signalRef.child(localUid).removeEventListener(it) }
        signalListener = null
        peerConnection?.close()
        peerConnection?.dispose()
        peerConnection = null
        factory?.dispose()
        factory = null
        eglBase?.release()
        eglBase = null
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) {}
        override fun onSetFailure(error: String?) {}
    }
}
