package art.yuletide.antlerpost

import art.yuletide.antlerpost.play.*
import art.yuletide.antlerpost.content.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.math.abs

class SignatureTest {
    private fun Post.pass(s:Double){repeat((s*100+.5).toInt()){update(.01)}}
    @Test fun gesturesAreLocalReplayableAndOnlyTheLatestFourAreHeard(){
        val keys=mutableListOf<String>()
        val p=Post {k,_,_,_->if(k.startsWith("concert"))keys+=k}
        for(i in listOf(2,1,3,5,7,4,0,6)){p.tap("house$i");p.pass(3.0)}
        p.pass(2.6)
        assertEquals(Phase.GIFT,p.phase)
        for((i,t) in listOf(1 to .36, 2 to .25, 3 to .64, 4 to .48, 5 to .29)){
            assertTrue(p.rail.pluck(i));p.pass(t)
        }
        assertEquals(4,p.signature.size)
        p.tap("reply");p.pass(1.04)
        val score=p.signature.reply
        assertEquals(listOf(2,3,4,5),score.map{it.house})
        assertEquals(score,Signature.parse(keys.single().substringAfter('~')))
        assertTrue(score.last().delayMs<=1090)
        assertTrue(score[2].delayMs-score[1].delayMs>score[1].delayMs)
        p.rail.pluck(0);p.pass(10.76)
        assertTrue(p.toys.any{it.id.startsWith("engraving")&&it.shown})
        p.pass(2.5)
        assertTrue(p.toys.none{it.id.startsWith("engraving")&&it.shown})
        p.tap("tree");assertEquals(keys.first(),keys.last())
        p.reset();assertEquals(0,p.signature.size);assertTrue(p.signature.reply.isEmpty())
    }
    @Test fun incompleteGesturesDoNotOverwriteTheMainSong(){
        val p=Post()
        p.tap("house3");p.pass(2.95)
        repeat(3){p.rail.pluck(3);p.pass(.34)}
        assertEquals("",p.signature.score())
        assertTrue(Signature.parse("7-0-0.0-654-0.1-766-7.8-1090-7").isEmpty())
        assertTrue(Signature.parse("0-0-0.1-0-0.1-500-7.2-900-7").isEmpty())
    }
    @Test fun realSamplesStayIdenticalUntilThePlayerCoda(){
        val folder=File("src/main/res/raw")
        val real=Take.ids.associateWith { Take.pcm(File(folder,"$it.wav").readBytes()) }
        val played=Chamber(real);val plain=Chamber(real)
        val name="concert21357406"
        played.input(Cue(name+"~6-0-0.6-339-0.5-620-4.3-1090-12"))
        plain.input(Cue(name))
        assertEquals(48,played.active)
        val a=ShortArray(768);val b=ShortArray(768)
        var diff=0L
        repeat(1800){
            played.render(a,Listener());plain.render(b,Listener())
            if(played.head<Signature.START*48000)assertArrayEquals(a,b)
            else for(i in a.indices)diff+=abs(a[i]-b[i])
        }
        assertTrue(diff>10000000)
        assertEquals(0,played.active)
    }
}
