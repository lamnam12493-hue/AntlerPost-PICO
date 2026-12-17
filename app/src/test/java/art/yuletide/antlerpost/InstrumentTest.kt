package art.yuletide.antlerpost

import art.yuletide.antlerpost.play.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class InstrumentTest {
    private data class Played(val name:String,val pos:V,val power:Double,val pitch:Double)
    private fun Post.pass(seconds:Double){
        var remaining=seconds
        while(remaining>.000001){
            val span=min(.017,remaining)
            update(span)
            remaining-=span
        }
    }
    @Test fun shortAndLongThrowsHaveDifferentWeightAndPlace(){
        val seen=mutableListOf<Played>()
        val p=Post {n,v,gain,tone ->seen+=Played(n,v,gain,tone)}
        assertTrue(p.begin());p.pull(p.ride.pull(5));seen.clear();p.release(true)
        p.pass(1.27);assertTrue(seen.isEmpty())
        val strength=mutableListOf<Double>()
        for(target in listOf(0,7)){
            assertTrue(p.begin())
            p.pull(p.ride.pull(target));p.pass(.19);assertEquals(target,p.target)
            seen.clear()
            p.release()
            assertEquals(Phase.FLY,p.phase)
            // The initial crack and hand position must never wait for a frame.
            assertEquals(listOf("send","swoosh"),seen.map{it.name})
            strength+=seen.first().power
            assertTrue(abs(seen[0].pos.x)<.19)
            assertTrue(if(target==0)seen[1].pos.x<0 else seen[1].pos.x>0)
            p.pass(.084)
            assertTrue(p.toys.first{it.id=="railImpulse"}.shown)
            p.pass(.48)
            assertEquals("starwake",seen.last().name)
            assertTrue((seen.last().pos-Town.mouths[target]).length()<.0001)
            p.pass(2.11)
            assertEquals(Phase.READY,p.phase)
            for(k in listOf("send","swoosh","starwake","pocket"))assertEquals(1,seen.count{it.name==k})
            assertTrue(seen.indexOfFirst{it.name=="pocket"}<seen.indexOfFirst{it.name.startsWith("voice")})
        }
        assertTrue(strength[1]>strength[0])
        val prior=p.order.toList()
        assertTrue(p.begin());p.pull(p.ride.pull(6));seen.clear();p.release(true)
        p.pass(1.25)
        // Two successful deliveries have already set off the mail train.
        // Its wheel and steam cues are independent of a cancelled pull.
        assertTrue(seen.map{it.name}.toString(),seen.all{it.name in setOf("depart","flutter","mailwheel")})
        assertEquals(2,p.sent)
        assertEquals(prior,p.order)
    }
    @Test fun eightDifferentMechanismsAndEightCorrectDestinations(){
        val p=Post()
        val order=listOf(7,6,4,0,2,5,1,3)
        for(k in order){p.tap("house$k");p.pass(2.911)}
        p.pass(2.35)
        assertEquals(order,p.order)
        assertEquals(8,p.toys.filter{it.id.startsWith("railGem")}.map{it.shape}.toSet().size)
        for(k in order){
            val base=p.toys.first {it.id=="railGem$k"}
            val move=p.toys.first {it.id=="railAction$k"}
            val head=p.toys.first {it.id=="railWing$k"}
            assertEquals(base.id,move.parent)
            val before=move.copy()
            p.tap(base.id)
            p.pass(.143)
            assertEquals(k,p.rail.last)
            assertTrue(base.shown && head.shown && head.p.z<base.p.z)
            assertNotEquals(before,move)
            p.pass(.648)
            val home=Town.mouths[k]
            val dx=head.p.x/head.p.z-home.x/home.z
            val dy=head.p.y/head.p.z-(home.y+.106)/home.z
            assertTrue("Different chimney $k",hypot(dx,dy)<.103)
            p.pass(.173)
            assertFalse(head.shown)
            assertTrue(p.toys.none{it.shown && it.id.startsWith("railWingTail")})
        }
        assertEquals(order,p.order)
        p.tap("reset")
        assertTrue(p.toys.none{it.shown && (it.id.startsWith("railWing")||it.id.startsWith("railGem"))})
    }
}
