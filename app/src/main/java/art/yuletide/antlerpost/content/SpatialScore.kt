package art.yuletide.antlerpost.content

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import android.util.Log
import art.yuletide.antlerpost.play.V
import java.util.concurrent.LinkedBlockingQueue
import kotlin.concurrent.thread
import kotlin.math.max

internal fun readMusic(ctx:Context):Map<String,Take> =
    Take.ids.associateWith { name ->
        val id=ctx.resources.getIdentifier(name,"raw",ctx.packageName)
        check(id!=0) { "Missing sound "+name }
        ctx.resources.openRawResource(id).use { Take.pcm(it.readBytes()) }
    }

/** Head-relative stereo follows each house, even while a long phrase plays.
 * No background loop. The audio worker blocks while the town is quiet. */
internal class SpatialScore(bank:Map<String,Take>, private val debug:Boolean) {
    private val mixer=Chamber(bank)
    private val events=LinkedBlockingQueue<Cue>()
    // Off by default. Enable the emulator's game cue log to reconstruct its
    // silent screen recordings. Never record any HMD or hand tracking data.
    private val cueSheet=debug && android.os.Build.HARDWARE.startsWith("ranchu") &&
        Log.isLoggable("AntlerScore",Log.DEBUG)
    @Volatile var listener=Listener()
    @Volatile private var closing=false
    @Volatile private var paused=false
    private val wake=Cue("")
    private var worker:Thread?=null
    @Volatile private var scoreSeconds=-1.0
    @Volatile private var observedAt=0L
    // The mixer writes ahead of the speakers. Read the playback head on the
    // audio thread and extrapolate only between two writes. Input tracking
    // continues at the headset's cadence even if the sound device stalls.
    fun animationStep(current:Double,dt:Double):Double{
        val stamp=observedAt
        val clock=scoreSeconds
        val gap=(System.nanoTime()-stamp)*1e-9
        if(clock<.0||gap !in .0.. .12)return dt
        val correction=clock+gap-current
        if(correction<-.16||correction>1.75)return dt
        return correction.coerceIn(.0,.95)
    }
    fun start() {
        if(worker!=null||closing)return
        worker=thread(name="AntlerPostAudio",isDaemon=true) {
            runCatching { audio() }.onFailure {
                if(!closing) Log.e("AntlerPost","Audio output failed",it)
            }
        }
    }
    fun cue(key:String, p:V, volume:Double,rate:Double) {
        if(!closing){
            if(key=="stop"||key.startsWith("concert"))scoreSeconds=-1.0
            if(debug && key!="tight" && key!="lock" && !key.startsWith("echo") && !key.startsWith("band"))
                Log.i("AntlerPost","Cue "+key)
            if(cueSheet)Log.d("AntlerScore","Mix $key ${p.x} ${p.y} ${p.z} $volume $rate ${listener.ride.x} ${listener.ride.z}")
            events.offer(Cue(key,p,volume,rate))
        }
    }
    fun pause(takeBreak:Boolean){ paused=takeBreak;events.offer(wake) }
    fun close(){ closing=true;events.offer(wake) }
    private fun audio(){
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val fmt=AudioFormat.ENCODING_PCM_16BIT
        val channels=AudioFormat.CHANNEL_OUT_STEREO
        val frames=Chamber.BLOCK
        val capacity=max(AudioTrack.getMinBufferSize(Chamber.HZ,channels,fmt),4*frames*4)
        val player=AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .setAudioFormat(AudioFormat.Builder().setEncoding(fmt).setSampleRate(Chamber.HZ).setChannelMask(channels).build())
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(capacity).build()
        if(debug)Log.i("AntlerPost","Audio ready at "+player.sampleRate+" Hz, "+player.bufferSizeInFrames+" frames")
        try{
            val data=ShortArray(frames*2)
            var started=false
            var baseline=0L
            var beginScore=-1L
            fun dispatch(c:Cue){
                if(c.key=="stop"){beginScore=-1L;scoreSeconds=-1.0}
                if(c.key.startsWith("concert"))beginScore=mixer.head
                mixer.input(c)
            }
            var tail=0
            val drain=2+player.bufferSizeInFrames/frames
            while(!closing){
                if(paused){
                    if(started){player.pause();started=false}
                    while(paused&&!closing){
                        val c=events.take()
                        if(c!==wake)dispatch(c)
                    }
                    continue
                }
                val idle=mixer.active==0 && tail==0
                if(idle&&started){
                    player.pause();player.flush();started=false
                    baseline=mixer.head;beginScore=-1L;scoreSeconds=-1.0
                }
                var cmd=if(idle)events.take() else events.poll()
                while(cmd!=null) {
                    if(cmd.key=="stop"){
                        if(started){player.pause();started=false}
                        player.flush();tail=0;baseline=mixer.head
                    }
                    if(cmd!==wake)dispatch(cmd)
                    cmd=events.poll()
                }
                if(closing||paused||mixer.active==0&&tail==0)continue
                if(mixer.active>0)tail=drain else tail--
                mixer.render(data,listener)
                if(!started){player.play();started=true}
                var sent=0
                while(sent<data.size&&!closing){
                    val n=player.write(data,sent,data.size-sent,AudioTrack.WRITE_BLOCKING)
                    check(n>0){"AudioTrack.write "+n}
                    sent+=n
                }
                if(beginScore>=0L){
                    val framesPlayed=(player.playbackHeadPosition.toLong() and 0xffffffffL)+baseline
                    val moment=framesPlayed-beginScore
                    scoreSeconds=max(0L,moment)/Chamber.HZ.toDouble()
                    observedAt=System.nanoTime()
                    if(moment>Chamber.HZ*13.2){beginScore=-1L;scoreSeconds=-1.0}
                }
            }
        }finally{
            runCatching { player.pause();player.flush() }
            player.release()
            events.clear()
        }
    }
}
