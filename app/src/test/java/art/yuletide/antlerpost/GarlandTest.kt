package art.yuletide.antlerpost

import art.yuletide.antlerpost.play.*
import org.junit.Assert.*
import org.junit.Test

class GarlandTest {
    private fun Post.tick(d:Double) {
        var q=d
        while(q>.000001){update(minOf(q,.08));q-=.08}
    }
    private fun Post.reply(factor:Double=1.0,reverse:Boolean=false,wrong:Boolean=false){
        tick(5.73)
        val call=mail.call
        assertEquals(SnowMail.Step.YOURS,mail.step)
        for(i in call.tune.indices){
            if(i>0)tick(if(reverse) .18 else call.gap(i-1)*factor)
            mail.side(BellSong.side(call.key(i)) xor (if(wrong&&i==1)1 else 0))
        }
        assertEquals(SnowMail.Step.DUET,mail.step)
        tick(5.76)
        assertEquals(SnowMail.Step.SENT,mail.step)
    }
    @Test fun noPenaltyForTheFirstTapAndKeepAnOriginalTempo(){
        val song=BellSong.invitation(0,null)
        assertTrue(Garland.inStep(song,doubleArrayOf(.31,.47)))
        assertTrue(Garland.inStep(song,doubleArrayOf(.47,.71)))
        assertTrue(Garland.inStep(song,doubleArrayOf(.24,.35)))
        assertTrue(Garland.inStep(song,doubleArrayOf(.35,.419)))
        assertFalse(Garland.inStep(song,doubleArrayOf(.42,.32)))
        assertFalse(Garland.inStep(song,doubleArrayOf(.37,.37)))
        assertFalse(Garland.inStep(song,doubleArrayOf(.19,3.3)))
        assertFalse(Garland.inStep(song,doubleArrayOf(.28,Double.NaN)))
    }
    @Test fun noFreeGiftOnListenAndNoLostObjectAfterPractice(){
        val game=Post()
        with(game){
            tap("postWing");tick(2.74)
            assertEquals(0,mail.garland.memory)
            assertTrue(mail.command(SnowMail.REPEAT));reply(wrong=true)
            assertFalse(mail.matched);assertEquals(0,mail.garland.memory)
            assertTrue(mail.command(SnowMail.RETRY));reply(reverse=true)
            assertEquals(1,mail.turn);assertEquals(1,mail.garland.memory)
            assertTrue(mail.command(SnowMail.RETRY));reply(1.21)
            assertEquals(1,mail.turn);assertEquals(65,mail.garland.memory)
            assertTrue(mail.garland.upgrade);assertFalse(mail.garland.fresh)
            assertTrue(mail.command(SnowMail.REPEAT));tick(4.5)
            assertFalse(mail.garland.awarded);assertEquals(65,mail.garland.memory)
            assertTrue(mail.command(SnowMail.RETRY));reply(wrong=true)
            assertEquals(65,mail.garland.memory)
            tap("nose");reset()
            assertEquals(65,mail.garland.memory)
            mail.command(SnowMail.LAST);tick(5.43)
            assertFalse(mail.garland.awarded)
            assertFalse(mail.command(SnowMail.RETRY))
            assertEquals(65,mail.garland.memory)
            assertEquals(0,mail.studio.opened);assertTrue(order.isEmpty())
        }
    }
    @Test fun aRealAnswerToALinkDoesNotForgeAnAnimalPrize(){
        val p=Post()
        assertTrue(p.mail.received("006324"))
        p.reply()
        assertTrue(p.mail.matched)
        assertEquals(0,p.mail.garland.count)
        assertFalse(p.mail.garland.awarded)
        assertEquals("006324",p.mail.previous!!.code)
    }
    @Test fun theSixVoicesCanReturnAndThereIsAnEncore(){
        val cues=mutableListOf<String>()
        val p=Post {s,_,_,_->cues.add(s)}
        val a=p.mail.garland
        p.tap("stocking");assertFalse(a.performing);p.tick(.57)
        for(i in 0..5){
            p.tap("paperStack")
            assertEquals(i,p.mail.voice)
            p.reply(if(i%2==0).87 else 1.34)
            assertTrue(a.has(i));assertTrue(a.sings(i));assertTrue(a.fresh)
            assertEquals(i+1,a.count)
            p.tap("toTown");p.tick(.176)
        }
        assertEquals(4095,a.memory)
        val saved=p.mail.saved
        cues.clear();p.tap("stocking");p.tick(1.231)
        assertTrue(a.performing)
        assertEquals(6,p.toys.count{it.id.startsWith("guestBody")&&it.shown})
        p.tap("stocking");p.tick(5.47)
        assertFalse(a.performing);assertEquals(22,cues.count{it.startsWith("railkey")})
        assertEquals(saved,p.mail.saved);assertEquals(0,p.mail.studio.opened)
        assertTrue(p.order.isEmpty());assertEquals(0,p.pals);assertEquals(0,p.stamps)
        val copy=Post()
        copy.mail.garland.restore(a.memory)
        copy.mail.restore(saved)
        for(i in listOf(4,0,3,1,2,5)){
            copy.tap("rhyme$i")
            assertEquals(i,copy.mail.voice)
            copy.reply()
            assertFalse(copy.mail.garland.fresh)
            assertEquals(6,copy.mail.turn)
            copy.tap("toTown")
        }
    }
    @Test fun badStorageAndInterruptedAttempts(){
        val p=Post()
        for(value in listOf(-1,65535,4096,Int.MIN_VALUE,4032)){
            p.mail.garland.restore(value)
            assertEquals(0,p.mail.garland.memory)
        }
        p.mail.garland.restore(4033)
        assertEquals(65,p.mail.garland.memory)
        p.tap("rhyme4");p.tick(5.59);p.mail.side(1);p.tap("rhyme1");p.tap("stocking")
        assertEquals(4,p.mail.voice)
        p.tap("nose");assertEquals("",p.mail.saved)
        assertEquals(65,p.mail.garland.memory)
        p.tap("camera");p.tap("rhyme1")
        assertFalse(p.mail.active)
    }
}
