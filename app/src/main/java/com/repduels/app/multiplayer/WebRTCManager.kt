package com.repduels.app.multiplayer

import android.content.Context
import android.graphics.ImageFormat
import androidx.camera.core.ImageProxy
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ValueEventListener
import com.repduels.app.data.FirebaseRepository
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.JavaI420Buffer
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.VideoFrame
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit

class WebRTCManager(
    private val context: Context,
    private val roomId: String,
    private val localUid: String,
    private val remoteUid: String,
    private val isOfferer: Boolean = localUid < remoteUid,
    private val onRemoteVideoTrack: ((VideoTrack) -> Unit)? = null,
    private val onConnectionStateChange: ((PeerConnection.PeerConnectionState) -> Unit)? = null
) {

    private val signalRef: DatabaseReference?
        get() = FirebaseRepository.databaseOrNull
            ?.getReference("duels")
            ?.child(roomId)
            ?.child("signal")

    private var eglBase: EglBase? = null
    private var factory: PeerConnectionFactory? = null
    private var videoSource: VideoSource? = null
    private var localVideoTrack: VideoTrack? = null
    private var peerConnection: PeerConnection? = null

    private var offerListener: ValueEventListener? = null
    private var answerListener: ValueEventListener? = null
    private var candidatesListener: ChildEventListener? = null

    private val pendingIceCandidates = mutableListOf<IceCandidate>()

    @Volatile
    private var remoteDescriptionSet: Boolean = false

    @Volatile
    private var isInitialized: Boolean = false

    @Volatile
    private var isDisposed: Boolean = false

    @Volatile
    var isPaused: Boolean = false

    fun getEglBaseContext(): EglBase.Context? = eglBase?.eglBaseContext

    fun initialize() {
        if (isInitialized || isDisposed) return
        val sig = signalRef ?: return

        runCatching {
            eglBase = EglBase.create()
            val initOptions = PeerConnectionFactory.InitializationOptions.builder(context.applicationContext)
                .createInitializationOptions()
            PeerConnectionFactory.initialize(initOptions)

            val eglContext = eglBase!!.eglBaseContext
            factory = PeerConnectionFactory.builder()
                .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglContext, true, true))
                .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglContext))
                .createPeerConnectionFactory()

            val source = factory?.createVideoSource(false)
            videoSource = source
            localVideoTrack = source?.let { factory?.createVideoTrack("repduels-video-$localUid", it) }
            localVideoTrack?.setEnabled(true)

            val iceServers = listOf(
                PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
                PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer()
            )
            val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
                sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            }

            peerConnection = factory?.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
                override fun onIceCandidate(candidate: IceCandidate) {
                    if (isDisposed) return
                    val payload = mapOf(
                        "sdpMid" to candidate.sdpMid,
                        "sdpMLineIndex" to candidate.sdpMLineIndex,
                        "candidate" to candidate.sdp
                    )
                    sig.child("candidates").child(localUid).push().setValue(payload)
                }

                override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) {
                    val track = receiver?.track() as? VideoTrack ?: return
                    onRemoteVideoTrack?.invoke(track)
                }

                override fun onConnectionChange(newState: PeerConnection.PeerConnectionState?) {
                    if (newState != null) {
                        onConnectionStateChange?.invoke(newState)
                    }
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

            localVideoTrack?.let { track ->
                peerConnection?.addTrack(track, listOf("repduels"))
            }

            runCatching {
                sig.child("candidates").child(localUid).onDisconnect().removeValue()
            }

            listenForSignals(sig)
            isInitialized = true

            if (isOfferer) {
                createOffer()
            }
        }
    }

    /**
     * Feeds a CameraX ImageProxy into the WebRTC VideoSource without claiming camera hardware.
     * Caller remains responsible for closing ImageProxy after both PoseLandmarker and WebRTC finish.
     */
    fun pushCameraFrame(imageProxy: ImageProxy) {
        if (isDisposed || !isInitialized || isPaused) return
        val source = videoSource ?: return
        if (imageProxy.format != ImageFormat.YUV_420_888 || imageProxy.planes.size < 3) return

        runCatching {
            val width = imageProxy.width
            val height = imageProxy.height
            val i420Buffer = JavaI420Buffer.allocate(width, height)
            try {
                val yPlane = imageProxy.planes[0]
                val uPlane = imageProxy.planes[1]
                val vPlane = imageProxy.planes[2]

                copyPlane(
                    src = yPlane.buffer,
                    rowStride = yPlane.rowStride,
                    pixelStride = yPlane.pixelStride,
                    width = width,
                    height = height,
                    dst = i420Buffer.dataY,
                    dstStride = i420Buffer.strideY
                )
                val chromaWidth = (width + 1) / 2
                val chromaHeight = (height + 1) / 2
                copyPlane(
                    src = uPlane.buffer,
                    rowStride = uPlane.rowStride,
                    pixelStride = uPlane.pixelStride,
                    width = chromaWidth,
                    height = chromaHeight,
                    dst = i420Buffer.dataU,
                    dstStride = i420Buffer.strideU
                )
                copyPlane(
                    src = vPlane.buffer,
                    rowStride = vPlane.rowStride,
                    pixelStride = vPlane.pixelStride,
                    width = chromaWidth,
                    height = chromaHeight,
                    dst = i420Buffer.dataV,
                    dstStride = i420Buffer.strideV
                )

                val timestampNs = TimeUnit.MICROSECONDS.toNanos(imageProxy.imageInfo.timestamp)
                    .takeIf { it > 0L } ?: System.nanoTime()
                val videoFrame = VideoFrame(i420Buffer, imageProxy.imageInfo.rotationDegrees, timestampNs)
                try {
                    source.capturerObserver.onFrameCaptured(videoFrame)
                } finally {
                    videoFrame.release()
                }
            } catch (t: Throwable) {
                i420Buffer.release()
                throw t
            }
        }
    }

    private fun copyPlane(
        src: ByteBuffer,
        rowStride: Int,
        pixelStride: Int,
        width: Int,
        height: Int,
        dst: ByteBuffer,
        dstStride: Int
    ) {
        val dup = src.duplicate()
        val limit = dup.limit()
        val rowBuffer = ByteArray(width)
        for (row in 0 until height) {
            val srcOffset = row * rowStride
            val dstOffset = row * dstStride
            if (srcOffset >= limit) break
            if (pixelStride == 1) {
                val count = minOf(width, limit - srcOffset)
                dup.position(srcOffset)
                dup.get(rowBuffer, 0, count)
            } else {
                for (col in 0 until width) {
                    val idx = srcOffset + col * pixelStride
                    if (idx >= limit) break
                    rowBuffer[col] = dup.get(idx)
                }
            }
            dst.position(dstOffset)
            dst.put(rowBuffer, 0, width)
        }
        dst.rewind()
    }

    fun createOffer() {
        val pc = peerConnection ?: return
        val sig = signalRef ?: return
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "false"))
        }
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription) {
                pc.setLocalDescription(SimpleSdpObserver(), desc)
                val payload = mapOf(
                    "type" to "offer",
                    "from" to localUid,
                    "sdp" to desc.description
                )
                sig.child("offer").setValue(payload)
            }
        }, constraints)
    }

    private fun listenForSignals(sig: DatabaseReference) {
        val offerL = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (isDisposed || !snapshot.exists()) return
                val from = snapshot.child("from").getValue(String::class.java)
                val sdp = snapshot.child("sdp").getValue(String::class.java) ?: return
                if (from == localUid) return

                val pc = peerConnection ?: return
                if (pc.signalingState() != PeerConnection.SignalingState.STABLE) return

                pc.setRemoteDescription(
                    object : SimpleSdpObserver() {
                        override fun onSetSuccess() {
                            remoteDescriptionSet = true
                            flushPendingCandidates()
                            pc.createAnswer(object : SimpleSdpObserver() {
                                override fun onCreateSuccess(desc: SessionDescription) {
                                    pc.setLocalDescription(SimpleSdpObserver(), desc)
                                    val payload = mapOf(
                                        "type" to "answer",
                                        "from" to localUid,
                                        "sdp" to desc.description
                                    )
                                    sig.child("answer").setValue(payload)
                                }
                            }, MediaConstraints())
                        }
                    },
                    SessionDescription(SessionDescription.Type.OFFER, sdp)
                )
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        offerListener = offerL
        sig.child("offer").addValueEventListener(offerL)

        val answerL = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (isDisposed || !snapshot.exists()) return
                val from = snapshot.child("from").getValue(String::class.java)
                val sdp = snapshot.child("sdp").getValue(String::class.java) ?: return
                if (from == localUid) return

                val pc = peerConnection ?: return
                if (pc.signalingState() != PeerConnection.SignalingState.HAVE_LOCAL_OFFER) return

                pc.setRemoteDescription(
                    object : SimpleSdpObserver() {
                        override fun onSetSuccess() {
                            remoteDescriptionSet = true
                            flushPendingCandidates()
                        }
                    },
                    SessionDescription(SessionDescription.Type.ANSWER, sdp)
                )
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        answerListener = answerL
        sig.child("answer").addValueEventListener(answerL)

        val candL = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                if (isDisposed || !snapshot.exists()) return
                val sdpMid = snapshot.child("sdpMid").getValue(String::class.java) ?: return
                val sdpMLineIndex = snapshot.child("sdpMLineIndex").getValue(Int::class.java) ?: return
                val candidateStr = snapshot.child("candidate").getValue(String::class.java) ?: return

                val candidate = IceCandidate(sdpMid, sdpMLineIndex, candidateStr)
                synchronized(pendingIceCandidates) {
                    if (remoteDescriptionSet) {
                        peerConnection?.addIceCandidate(candidate)
                    } else {
                        pendingIceCandidates.add(candidate)
                    }
                }
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onChildRemoved(snapshot: DataSnapshot) {}
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onCancelled(error: DatabaseError) {}
        }
        candidatesListener = candL
        sig.child("candidates").child(remoteUid).addChildEventListener(candL)
    }

    private fun flushPendingCandidates() {
        val pc = peerConnection ?: return
        synchronized(pendingIceCandidates) {
            while (pendingIceCandidates.isNotEmpty()) {
                pc.addIceCandidate(pendingIceCandidates.removeAt(0))
            }
        }
    }

    fun dispose() {
        if (isDisposed) return
        isDisposed = true
        isInitialized = false

        val sig = signalRef
        offerListener?.let { l -> runCatching { sig?.child("offer")?.removeEventListener(l) } }
        answerListener?.let { l -> runCatching { sig?.child("answer")?.removeEventListener(l) } }
        candidatesListener?.let { l -> runCatching { sig?.child("candidates")?.child(remoteUid)?.removeEventListener(l) } }
        offerListener = null
        answerListener = null
        candidatesListener = null

        runCatching { sig?.child("candidates")?.child(localUid)?.onDisconnect()?.cancel() }
        runCatching { sig?.child("candidates")?.child(localUid)?.removeValue() }

        synchronized(pendingIceCandidates) {
            pendingIceCandidates.clear()
        }

        runCatching { localVideoTrack?.dispose() }
        localVideoTrack = null
        runCatching { videoSource?.dispose() }
        videoSource = null
        runCatching {
            peerConnection?.close()
            peerConnection?.dispose()
        }
        peerConnection = null
        runCatching { factory?.dispose() }
        factory = null
        runCatching { eglBase?.release() }
        eglBase = null
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) {}
        override fun onSetFailure(error: String?) {}
    }
}
