package art.yuletide.antlerpost

import art.yuletide.antlerpost.play.*
import art.yuletide.antlerpost.content.*
import org.junit.Test
import org.junit.Assert.*

class DeliveryTest {
    private fun Post.advance(seconds:Double){
        var left=seconds
        while(left>1e-7){
            val step=minOf(left,.053)
            update(step);left-=step
        }
    }
    private val order=listOf(2,1,3,5,7,4,0,6)
    private fun Post.allLights(){
        for(i in this@DeliveryTest.order){tap("house$i");advance(3.17)}
        advance(2.21)
        assertEquals(Phase.GIFT,phase)
        assertEquals(this@DeliveryTest.order,this.order)
    }
    private fun closed(p:V)=Fingers(p+V(.004),p-V(.004))
    private fun open(p:V)=Fingers(p,p+V(.082))
    @Test fun leftParcelRightBellAndReverse(){
        for(h in 0..1){
            val cues=mutableListOf<String>()
            val p=Post{s,_,_,_->cues.add(s)}
            val hands=DeliveryHands(p)
            val bell=p.ride.hand(1-h)
            val pull=Post.home+V(.0,-.067,.0)
            fun both(parcel:Fingers?,other:Fingers?,dt:Double=.016){
                if(h==0)hands.sample(parcel,other,dt) else hands.sample(other,parcel,dt)
                p.update(dt)
            }
            both(open(Post.home),open(bell))
            both(closed(Post.home),null)
            both(closed(pull),closed(bell))
            assertEquals("parcel",p.held)
            assertEquals(2,p.target)
            assertEquals(2-h,p.ride.accent)
            assertTrue(cues.contains(if(h==0)"strings" else "glass"))
            // Losing just the bell does not cancel or release a held parcel.
            both(closed(pull),null,.188)
            assertEquals("parcel",p.held)
            both(open(pull),null)
            assertEquals(Phase.FLY,p.phase)
            p.advance(1.885)
            assertEquals(listOf(2),p.order)
            assertEquals(1,p.sent)
            assertTrue(cues.contains(if(h==0)"starglide" else "iceflight"))
        }
    }
    @Test fun twoPhysicalBellsAndNoAccidentalThrowOnTrackingLoss(){
        val cues=mutableListOf<String>()
        val p=Post{s,_,_,_->cues.add(s)}
        val h=DeliveryHands(p)
        h.sample(closed(p.ride.hand(0)),closed(p.ride.hand(1)),.016)
        assertEquals(3,p.ride.motif)
        assertEquals(listOf("glass","strings","together"),cues)
        h.sample(null,null,.23)
        p.advance(.205)
        h.sample(null,closed(Post.home),.017)
        h.sample(null,closed(Post.home+V(.037,-.12,.0)),.017)
        p.advance(.1)
        h.sample(null,null,.25)
        assertEquals(Phase.READY,p.phase)
        assertEquals("",p.held)
        assertEquals(0,p.sent)
        assertFalse(h.direct)
    }
    @Test fun sweepingIndexPlaysAllEightWithNoScoreOrRepeat(){
        val cues=mutableListOf<String>()
        val p=Post{s,_,_,_->if(s.startsWith("railkey"))cues.add(s)}
        p.allLights()
        val h=DeliveryHands(p)
        for(i in 0 until 8){
            val pos=p.rail.home(i)
            h.sample(open(pos+V(.0,.0,.091)),null,.016)
            h.sample(open(pos),null,.016)
            repeat(17){p.update(.033);h.sample(open(pos),null,.033)}
        }
        assertEquals((0..7).map{"railkey$it"},cues)
        assertEquals(order,p.order)
        assertEquals(8,p.sent)
        assertEquals(Phase.GIFT,p.phase)
    }
    @Test fun rapidPassPlaysEveryCrossedKeyOnceInEitherDirection(){
        val keys=mutableListOf<String>()
        val p=Post{s,_,_,_->if(s.startsWith("railkey"))keys.add(s)}
        p.allLights()
        val a=p.rail.home(2)
        val b=p.rail.home(7)
        p.rail.brush(a,b,-1)
        assertEquals(listOf("railkey2","railkey3","railkey7"),keys)
        p.advance(.37)
        keys.clear()
        p.rail.brush(b,a,-1)
        assertEquals(listOf("railkey7","railkey3","railkey2"),keys)
        keys.clear()
        p.rail.brush(V(.55,.47,.23),a,-1)
        assertTrue(keys.isEmpty())
    }
    @Test fun fiveStopsAndFortyAims(){
        val p=Post()
        val h=DeliveryHands(p)
        for(k in listOf(-1,-2,-1,0,1,2,1,0)){
            val side=if(k<p.ride.stop)0 else 1
            val s=p.ride.hand(side)
            fun hand(f:Fingers){
                if(side==0)h.sample(f,null,.016) else h.sample(null,f,.016)
                p.update(.018)
            }
            hand(open(s));hand(closed(s))
            val out=s+V((side*2-1)*.057)
            hand(closed(out));hand(open(out))
            assertTrue(p.ride.moving)
            assertEquals(k,p.ride.stop)
            assertFalse(p.ride.shift(1))
            p.advance(1.946)
            assertFalse(p.ride.moving)
            for(i in 0..7){
                assertTrue(p.begin())
                p.pull(p.ride.pull(i))
                assertEquals(i,p.target)
                p.release(true)
            }
        }
        assertEquals(.0,p.ride.origin.length(),1e-7)
    }
    @Test fun soundAndShapeFollowTheSamePhraseEvenWithoutSoundOutput(){
        val p=Post()
        p.allLights()
        p.tap("reply");p.advance(.876)
        val seen=mutableListOf<Int>()
        val jumps=mutableSetOf<Int>()
        val audible=mutableSetOf<Int>()
        var previous=-1
        repeat(776){
            val age=p.songTime
            val frame=p.measure
            if(frame!=previous){seen.add(p.singer);previous=frame}
            if(p.skyScore.pitch>0)jumps.add(p.skyScore.pitch)
            if(p.skyScore.level[p.singer]>.11)audible.add(p.singer)
            val last=(0..7).last{age>=Town.cueAt(it)}
            assertEquals(last,frame)
            assertTrue(p.toys.all{it.p.sane()&&it.size.sane()})
            p.update(1.0/60)
        }
        assertEquals(order,seen)
        assertEquals((0..7).toSet(),audible)
        assertEquals(setOf(67,69,71,72,74,76,77,79,81,83,84),jumps)
        assertTrue(p.toys.any{it.id.startsWith("railGem")&&it.shown})
        p.reset()
        assertFalse(p.toys.any{it.shown && listOf("railGem","railWing","verse","round","vault","melody").any{label ->it.id.startsWith(label)}})
        assertTrue(p.order.isEmpty())
    }
    @Test fun allExtraLandingsHaveASeparateResponse(){
        val p=Post()
        val extras=(8..13).toList()+listOf(15)+(22..27).toList()
        for(k in extras){
            if(k==15){assertTrue(p.begin());p.pull(V(.0795,-.066));p.release()}else p.tap(when(k){
                8->"spruce";9->"clock";10->"snow";11->"rink";12->"train";13->"comet"
                22->"postie";23->"hare";24->"fox";25->"fawn";26->"cubby";else->"robin"})
            p.advance(2.876)
            assertEquals(k,p.lastHit)
            assertEquals(Phase.READY,p.phase)
        }
        assertTrue(p.discovered.all{it})
        assertTrue(p.order.isEmpty())
    }
}
