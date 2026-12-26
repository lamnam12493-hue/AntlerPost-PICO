package art.yuletide.antlerpost.content

import art.yuletide.antlerpost.play.Finale
import art.yuletide.antlerpost.play.AltMusic
import art.yuletide.antlerpost.play.Signature
import art.yuletide.antlerpost.play.Town
import art.yuletide.antlerpost.play.V
import art.yuletide.antlerpost.play.Z
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

/** All game voices enter one 48 kHz sample clock, including each neighbor's response. */
internal class Take(val rate:Int,val mono:ShortArray) {
    companion object {
        fun pcm(wav:ByteArray):Take {
            val b=ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)
            require(wav.size>44 && b.getInt(0)==0x46464952 && b.getInt(8)==0x45564157)
            require(b.getShort(20).toInt()==1 && b.getShort(22).toInt()==1 && b.getShort(34).toInt()==16)
            val hz=b.getInt(24)
            val n=b.getInt(40)/2
            require(hz in 16000..48000 && b.getInt(36)==0x61746164 && n>0 && n*2+44<=wav.size)
            b.position(44)
            return Take(hz,ShortArray(n).also { b.asShortBuffer().get(it) })
        }
        val ids=buildList {
            addAll(listOf("boop","branches","cuckoo","lock","open","pluck","poof","reply","roof","send","swoosh","snapphoto","starwake","pocket","skateseq","startrail","tight","train",
                "salute","flutter","bunny","vixen","depart","mailwheel","midnight","forest","lantern","robin",
                "glass","strings","together","iceflight","starglide","flake","twirl","bumper","stopbell","runners"))
            addAll(AltMusic.envelopes.keys)
            for(j in 0 until Town.COUNT) {
                add("band"+j);add("railkey"+j)
                for(h in 0 until Town.COUNT){
                    add("voice"+h+"bar"+j)
                    if(j!=0)add("echo"+h+"bar"+j)
                }
            }
        }
    }
}

internal data class Listener(val eye:V=Z,val right:V=V(1.0,0.0,0.0),val ride:V=Z)
internal data class Cue(val key:String,val from:V=Z,val volume:Double=1.0,val speed:Double=1.0)

internal class Chamber(private val samples:Map<String,Take>){
    companion object {
        const val HZ=48000
        const val BLOCK=384
    }
    private class Part(val start:Long, val play:Cue, val take:Take){
        // Keep a hand-sized sound attached to the sled. A distant echo may
        // reuse the same instrument, so an instrument name alone is insufficient.
        val local=play.from.z in -.72..-.19 && (play.key=="glass"||play.key=="strings"||
            play.key=="pluck"||play.key=="tight"||play.key=="send"||play.key=="runners"||
            play.key=="stopbell"||play.key.startsWith("railkey"))
        var sample=.0
        val rate=take.rate.toDouble()*play.speed/HZ
        var l=-1f
        var r=-1f
    }
    private val instruments=ArrayList<Part>(58)
    private val mix=FloatArray(BLOCK*2)
    var head=0L
        private set
    val active get()=instruments.size

    private fun schedule(c:Cue,offset:Long=0L){
        val clip=samples[c.key]?:return
        if(instruments.size<76)instruments.add(Part(head+offset,c,clip))
    }

    fun input(c:Cue) {
        if(c.key=="stop"){instruments.clear();return}
        if(!c.key.startsWith("concert")){schedule(c);return}
        val key=c.key.removePrefix("concert").substringBefore('~')
        val order=key.substringBefore('@').map{ it.digitToIntOrNull()?:return }
        if(order.sorted()!=(0 until Town.COUNT).toList())return
        val ending=if('@' in key) Finale.entries.firstOrNull{ it.bit.toString()==key.substringAfter('@') }?:return
            else Finale.forHouse(order.last())
        instruments.clear()
        for((j,h) in order.withIndex()){
            val prefix=ending.part(j)
            val at=(Town.cueAt(j)*HZ).roundToLong()
            schedule(Cue(prefix+"voice"+h+"bar"+j,Town.mouths[h],.90),at)
            schedule(Cue(prefix+"band"+j,V(.0,.237,-1.68),.72),at)
            for(k in 0 until j){
                val i=order[k]
                schedule(Cue(prefix+"echo"+i+"bar"+j,Town.mouths[i],.451),at)
            }
        }
        for(n in Signature.parse(c.key.substringAfter('~',""))){
            schedule(Cue("railkey"+n.house,Town.mouths[n.house],.604,n.speed),(n.start*HZ).roundToLong())
        }
    }

    fun render(out:ShortArray,listener:Listener){
        mix.fill(0f)
        for(n in instruments.lastIndex downTo 0) {
            val part=instruments[n]
            if(part.start>=head+BLOCK)continue
            val stage=part.play.from
            val p=(if(stage.z<-.8)(stage-listener.ride)*Town.WORLD else stage)-listener.eye
            val r=listener.right
            val distance=p.length()
            val lateral=p.x*r.x+p.y*r.y+p.z*r.z
            val pan=if(part.local)(1.77*lateral/max(.37,distance)).coerceIn(-.84,.84)
                else (1.28*lateral/max(.47,distance)).coerceIn(-.81,.81)
            val gain=part.play.volume*if(part.local)(1.14-.19*((distance-.39)/.42).coerceIn(.0,1.0)) else 1.0
            val left=(gain*sqrt((1-pan)*.5)).toFloat()
            val right=(gain*sqrt((1+pan)*.5)).toFloat()
            if(part.l<0){part.l=left;part.r=right}
            val dl=(left-part.l)/BLOCK;val dr=(right-part.r)/BLOCK
            val data=part.take.mono
            var a=part.sample
            var pos=max(0L,part.start-head).toInt()
            while(pos<BLOCK&&a<data.size-1){
                val i=a.toInt()
                val v=data[i]+(data[i+1]-data[i])*(a-i).toFloat()
                mix[pos*2]+=v*part.l
                mix[pos*2+1]+=v*part.r
                part.l+=dl;part.r+=dr
                pos++;a+=part.rate
            }
            part.l=left;part.r=right
            part.sample=a
            if(a>=data.size-1)instruments.removeAt(n)
        }
        for(i in mix.indices){
            val x=mix[i]*.89f
            // Smooth knee, with headroom left for the final bell and the simultaneous voices.
            val d=abs(x)-21800f
            out[i]=(if(d<0)x else sign(x)*(21800f+10800f*d/(10800f+d))).roundToInt().toShort()
        }
        head+=BLOCK
    }
}
