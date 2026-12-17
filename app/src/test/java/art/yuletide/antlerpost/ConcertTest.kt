package art.yuletide.antlerpost

import art.yuletide.antlerpost.content.*
import art.yuletide.antlerpost.play.*
import org.junit.Test
import org.junit.Assert.*
import java.io.File
import kotlin.math.abs
import kotlin.math.sqrt

class ConcertTest {
    private val source=File("src/main/res/raw")
    private fun load()=Take.ids.associateWith { key->Take.pcm(File(source,"$key.wav").readBytes()) }
    @Test fun completeBankWithRealAudioAndTimeAlignedLights(){
        val all=load()
        assertEquals(309,all.size)
        for((name,clip) in all){
            val track=when{
                name in AltMusic.envelopes -> AltMusic.envelopes.getValue(name)
                name.startsWith("voice")->Resonance.voice[name[5].digitToInt()][name.last().digitToInt()]
                name.startsWith("echo")->Resonance.echo[name[4].digitToInt()][name.last().digitToInt()]
                name.startsWith("band")->Resonance.band[name.last().digitToInt()]
                name.startsWith("railkey")->Resonance.railkey[name.last().digitToInt()]
                else ->Resonance.effects.getValue(name)
            }
            val duration=clip.mono.size.toDouble()/clip.rate
            assertTrue(name,abs(track.length/128.0-duration)<.03126)
            assertEquals(.0,Resonance.read(track,-.04),.0)
            assertEquals(.0,Resonance.read(track,duration+.033),.0)
            val n=track.length/4
            var bright=0
            var sounding=0
            for(i in 0 until n){
                val lo=(i*clip.rate/32.0).toInt()
                val hi=minOf(clip.mono.size,lo+clip.rate/55)
                var acc=.0
                for(k in lo until hi){val s=clip.mono[k].toDouble()/32768.0;acc+=s*s}
                val rms=sqrt(acc/maxOf(1,hi-lo))
                if(rms>.027){
                    sounding++
                    if(Resonance.read(track,i/32.0)>.024)bright++
                }
            }
            assertTrue(name,bright>=.98*sounding)
        }
    }
    @Test fun fullFinaleStereoThenQuiet(){
        val mixer=Chamber(load())
        val out=ShortArray(Chamber.BLOCK*2)
        mixer.input(Cue("concert21357406"))
        assertEquals(44,mixer.active)
        var head=0L
        val energy=DoubleArray(8)
        var side=.0;var max=0;var overload=0
        while(mixer.active>0&&head<15*Chamber.HZ){
            val sec=head.toDouble()/Chamber.HZ
            val bar=(0..7).last{Town.cueAt(it)<=sec}
            mixer.render(out,Listener())
            for(n in 0 until Chamber.BLOCK){
                val a=out[2*n].toInt()
                val b=out[2*n+1].toInt()
                if(abs(a)>32699||abs(b)>32699)overload++
                max=maxOf(max,abs(a),abs(b))
                energy[bar]+=a.toDouble()*a+b.toDouble()*b
                side+=abs(a-b)
            }
            head+=Chamber.BLOCK
        }
        assertEquals(head,mixer.head)
        assertEquals(0,mixer.active)
        assertTrue(head>Town.END*Chamber.HZ)
        assertTrue(energy.all{ it>1.5e10 })
        assertTrue(max in 9000..32700)
        assertTrue(side/head>110.0)
        assertEquals(0,overload)
        mixer.render(out,Listener())
        assertTrue(out.all{it.toInt()==0})
    }
    @Test fun twoHandChordsOverTheFinaleLeaveHeadroomAndEndInSilence(){
        val mixer=Chamber(load())
        val out=ShortArray(Chamber.BLOCK*2)
        val ticks=Chamber.BLOCK.toDouble()/Chamber.HZ
        var routed=0
        var listen=false
        val p=Post {k,point,vol,speed->
            // The train continues to make independent wheel sounds after the score.
            if(listen && k!="depart" && k!="flutter" && k!="mailwheel"){
                if(k.startsWith("railkey"))routed++
                mixer.input(Cue(k,point,vol,speed))
            }
        }
        val order=listOf(2,1,3,5,7,4,0,6)
        for(i in order){
            p.tap("house$i")
            repeat(14){p.update(.22)}
        }
        repeat(12){p.update(.24)}
        assertEquals(Phase.GIFT,p.phase)
        listen=true
        p.tap("reply")
        var level=0
        var peakVoices=0
        var sustain=0
        var pairs=0
        var priorChordAge=42.0
        for(k in 0 until (17/ticks).toInt()){
            val offset=k-136
            if(offset>=0&&offset%21==0&&offset<1344){
                val i=(offset/21)%4
                p.tap("railGem"+order[i*2])
                p.tap("railGem"+order[i*2+1])
                if(i==0){p.ride.strike(0);p.ride.strike(1)}
            }
            p.update(ticks)
            if(p.choir.paired&&p.choir.pairAge<priorChordAge)pairs++
            priorChordAge=p.choir.pairAge
            peakVoices=maxOf(peakVoices,mixer.active)
            mixer.render(out,Listener())
            for(x in out){
                level=maxOf(level,abs(x.toInt()))
                if(abs(x.toInt())>30500)sustain++
            }
        }
        assertEquals(128,routed)
        assertTrue(pairs>=5)
        assertTrue("voices $peakVoices",peakVoices in 45..75)
        assertTrue("peak $level",level in 12000..32599)
        assertTrue("overloaded samples $sustain",sustain<52)
        assertEquals(order,p.order)
        assertEquals(0,mixer.active)
        assertTrue(out.all{it.toInt()==0})
    }
    @Test fun headTurnReversesStereoAndResetStopsScheduledVoices(){
        val mixer=Chamber(load())
        val out=ShortArray(Chamber.BLOCK*2)
        val right=V(.52,.0,-.62)
        fun rightBias(orientation:Double):Double{
            mixer.input(Cue("glass",right))
            var result=0.0
            repeat(23){
                mixer.render(out,Listener(right=V(orientation)))
                for(j in 0 until Chamber.BLOCK)result+=abs(out[2*j+1].toInt())-abs(out[2*j].toInt())
            }
            mixer.input(Cue("stop"));return result
        }
        assertTrue(rightBias(1.0)>0)
        assertTrue(rightBias(-1.0)<0)
        mixer.input(Cue("concert21357406"))
        mixer.render(out,Listener())
        mixer.input(Cue("stop"))
        repeat(14){mixer.render(out,Listener());assertTrue(out.all{it.toInt()==0})}
    }
}
