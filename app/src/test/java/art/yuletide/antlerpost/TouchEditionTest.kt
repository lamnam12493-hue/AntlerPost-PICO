package art.yuletide.antlerpost

import art.yuletide.antlerpost.play.*
import art.yuletide.antlerpost.content.*
import org.junit.Test
import org.junit.Assert.*
import kotlin.math.abs

class TouchEditionTest {
    private fun open(v:V)=Fingers(v,v+V(.079))
    private fun pinch(v:V)=Fingers(v+V(.004),v-V(.004))
    private fun Post.station(n:Int){
        repeat(abs(n)){
            assertTrue(ride.shift(if(n>0)1 else -1))
            repeat(3){update(.8)}
        }
        assertEquals(n,ride.stop)
        assertFalse(ride.moving)
    }
    @Test fun frontRowRemainsInReachWithCombinedDownAndBackMovement(){
        var count=0
        for(stop in -2..2){
            val p=Post()
            p.station(stop)
            for(i in 0..4)for(x in listOf(-.012,.0,.012))for(y in listOf(-.012,.0,.012))for(z in listOf(.0,.025,.052,.070)){
                assertTrue(p.begin())
                val v=p.ride.pull(i)+V(x,y,z)
                p.pull(v)
                assertEquals("station $stop, pull $v",i,p.target)
                count++;p.release(true)
            }
        }
        assertEquals(900,count)
    }
    @Test fun eitherHandCanSendToEveryRoofFromEveryStop(){
        for(stop in -2..2)for(i in 0..7)for(left in listOf(false,true)){
            val p=Post()
            p.station(stop)
            val hands=DeliveryHands(p)
            fun frame(f:Fingers){hands.sample(if(left)f else null,if(left)null else f,.016);p.update(.016)}
            frame(open(Post.home));frame(pinch(Post.home))
            assertEquals(Phase.PULL,p.phase)
            val v=Post.home+p.ride.pull(i)+V(.0,.0,.043)
            frame(pinch(v))
            assertEquals("station $stop",i,p.target)
            frame(open(v))
            assertEquals(Phase.FLY,p.phase)
            repeat(4){p.update(.7)}
            assertEquals(listOf(i),p.order)
        }
    }
    @Test fun gloveFallsBackToFingertipsAndHidesOnLoss(){
        val p=Post()
        val h=DeliveryHands(p)
        val base=Post.home
        val joints=arrayOfNulls<V>(21)
        joints[0]=base+V(0.0,-.035,.130)
        for(i in 1..5)for(j in 0..3)joints[1+(i-1)*4+j]=base+V(.018*(i-2),.0,.021*(3-j))
        val f=Fingers(base,base+V(-.075),joints)
        fun shown(s:String)=p.toys.count{it.id.startsWith("fingerGlove")&&it.id.contains(s)&&it.shown}
        h.sample(f,f,.016)
        assertEquals(2,shown("Palm"));assertEquals(30,shown("Digit"))
        h.sample(null,pinch(base),.016)
        assertEquals(0,shown("Palm"));assertEquals(2,shown("Light"))
        assertEquals(Phase.PULL,p.phase)
        h.sample(null,null,.21)
        assertEquals(0,shown("Glove"));assertEquals(Phase.READY,p.phase)
        h.sample(null,pinch(base),.02);assertEquals(Phase.READY,p.phase)
        p.update(.23);h.sample(null,open(base),.02);h.sample(null,pinch(base),.02)
        assertTrue(h.direct);h.interrupt()
        assertEquals(0,shown("Glove"));assertTrue(p.order.isEmpty())
    }
    @Test fun eachRaisedKeyOnlyFiresOnceAndSpacesAreEmpty(){
        val p=Post();val events=mutableListOf<String>()
        val h=DeliveryHands(p){events.add(it)}
        for(i in 0..5){
            val center=DeckKeys.centers[i]
            repeat(14){p.update(.05);h.sample(open(center),null,.05)}
            h.rayKey(DeckKeys.names[i]) // the same poke can arrive by two input paths
            assertEquals(i+1,events.size)
            h.sample(open(center+V(.067)),null,.04)
        }
        assertEquals(DeckKeys.names.take(6),events)
        assertEquals(-1,DeckKeys.closest(V(.0,-.303,-.442)*Post.BOARD))
    }
    @Test fun foxKeepsakeSurvivesClosingBeforeAndAfterHanging(){
        val p=Post()
        p.tap("rhyme1")
        repeat(6){p.update(.9)}
        val c=p.mail.call
        for(j in c.tune.indices){
            if(j>0)p.update(c.gap(j-1))
            p.mail.side(BellSong.side(c.key(j)))
        }
        repeat(7){p.update(.87)}
        assertEquals(130,p.mail.garland.memory)
        assertEquals(1,p.keepsakes.waiting);assertEquals(-1,p.keepsakes.carrying)
        fun resume(prev:Post)=Post().apply{
            mail.garland.restore(prev.mail.garland.memory)
            keepsakes.restore(prev.keepsakes.places,true)
            update(.016);update(.6)
        }
        val q=resume(p)
        val h=DeliveryHands(q)
        val pos=q.keepsakes.position(1)
        h.sample(open(pos),null,.016)
        h.sample(pinch(pos),null,.016)
        assertEquals(1,q.keepsakes.carrying)
        val r=resume(q);val a=DeliveryHands(r)
        assertEquals(1,r.keepsakes.carrying)
        a.sample(open(Z),null,.016);a.sample(open(r.keepsakes.hook(0)),null,.016)
        r.update(.9);assertEquals(1,r.keepsakes.where(1))
        assertTrue(r.keepsakes.position(1).x<0)
        val t=resume(r)
        assertTrue(t.keepsakes.touch("fingerPresent1"));t.update(.45)
        assertTrue(t.keepsakes.touch("fingerHook1"));t.update(.9)
        assertEquals(2,t.keepsakes.where(1));assertTrue(t.keepsakes.position(1).x>0)
        assertEquals(130,resume(t).mail.garland.memory)
        assertEquals(2,resume(t).keepsakes.where(1))
    }
    @Test fun legacyAndSixOnOneRail(){
        val p=Post()
        p.mail.garland.restore(4095)
        p.keepsakes.restore(-1,true)
        for(i in 0..5)assertEquals(1+i%2,p.keepsakes.where(i))
        p.keepsakes.restore(1365,true);p.update(.67)
        for(i in 0..5){
            val v=p.keepsakes.position(i)
            assertTrue(v.x<0);assertEquals("fingerPresent$i",p.keepsakes.hit(v))
        }
    }
    @Test fun bellsReverseChannelsAfterTurningAround(){
        val p=Post()
        for(i in 0..1)for(turn in listOf(-1.0,1.0)){
            val m=Chamber(mapOf("glass" to Take(48000,ShortArray(1024){1000})))
            m.input(Cue("glass",p.ride.hand(i)))
            val out=ShortArray(Chamber.BLOCK*2);m.render(out,Listener(right=V(turn)))
            val delta=out.indices.step(2).sumOf{abs(out[it].toInt())-abs(out[it+1].toInt())}
            assertTrue(delta*turn*(1-2*i)>0)
        }
    }

    @Test fun officeStampsTurnIntoBellKeysOnlyWhileAnswering(){
        for(i in 0..5){
            val p=Post()
            val h=DeliveryHands(p){p.tap(it)}
            assertFalse(DeckKeys.enabled(6,p))
            val tip=DeckKeys.centers[8+i]
            assertTrue(tip.length()<.46)
            repeat(4){p.update(.04);h.sample(null,open(tip),.04)}
            assertTrue(p.mail.active);assertEquals(i,p.mail.voice)
            assertFalse(DeckKeys.enabled(8+i,p))
            assertEquals(6,DeckKeys.closest(DeckKeys.centers[6],post=p))
            assertEquals(7,DeckKeys.closest(DeckKeys.centers[7],post=p))
        }
    }
    @Test fun aPinchWithRayEventsOnlyGripsOnce(){
        val events=mutableListOf<String>()
        val p=Post{cue,_,_,_->events.add(cue)}
        val h=DeliveryHands(p)
        h.sample(open(Post.home),null,.016)
        h.drag("parcel")
        assertTrue(p.held.isEmpty())
        h.sample(pinch(Post.home),null,.016)
        h.tap("parcel")
        h.sample(open(Post.home),null,.016)
        h.tap("parcel")
        assertEquals(Phase.ASSIST,p.phase)
        assertEquals(1,events.count{it=="pluck"})
    }
    @Test fun mailNoticeStartsAfterFirstDeliveryAndIsDismissedByVisit(){
        val p=Post()
        p.update(.5)
        assertNull(p.keepsakes.hint)
        p.tap("house2");repeat(5){p.update(.76)}
        assertTrue(p.keepsakes.hint?.contains("邮局")==true)
        p.keepsakes.visit()
        assertNull(p.keepsakes.hint)
    }

    @Test fun aCarriedPresentFollowsOneFingerAndReturnsToReachAfterTrackingLoss(){
        val p=Post()
        p.mail.garland.restore(2)
        p.update(.1);p.update(.4)
        val h=DeliveryHands(p)
        h.sample(open(Z),null,.016)
        h.sample(open(p.keepsakes.position(1)),null,.016)
        assertEquals(1,p.keepsakes.carrying)
        val v=V(.093,-.098,-.348)
        h.sample(open(v),open(V(-.133,-.27,-.404)),.016);p.update(.25)
        assertTrue((p.keepsakes.position(1)-v).length()<.045)
        h.sample(null,null,.25);p.update(.3)
        assertTrue(p.keepsakes.position(1).x<0)
        assertEquals(1,p.keepsakes.carrying)
        p.keepsakes.look(.96);p.update(.4)
        assertTrue(p.keepsakes.position(1).z>.30)
        p.keepsakes.look(-.72);p.update(.3)
        assertTrue(p.keepsakes.position(1).z<-.30)
    }

    @Test fun eachCharmStaysTiedToTheMovingWoodenRim(){
        val p=Post()
        p.mail.garland.restore(4095)
        val sled=p.toys.single{it.id=="sled"}
        for(side in 1..2){
            p.keepsakes.restore(1365*side,true)
            repeat(6){
                p.update(.36)
                for(i in 0..5){
                    val gift=p.keepsakes.position(i)
                    val knot=p.toys.single{it.id=="fingerClip$i"}
                    val ribbon=p.toys.single{it.id=="fingerRibbon$i"}
                    assertTrue(knot.shown&&ribbon.shown)
                    assertTrue(knot.p.y<gift.y)
                    assertTrue((knot.p-sled.p).length()<.49)
                    assertEquals((knot.p-gift).length(),ribbon.size.x,1e-6)
                    assertTrue((ribbon.p-(knot.p+gift)*.5).length()<.0001)
                    for(j in 0 until i)assertTrue((gift-p.keepsakes.position(j)).length()>.052)
                }
            }
        }
    }
}
