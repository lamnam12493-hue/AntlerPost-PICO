package art.yuletide.antlerpost

import art.yuletide.antlerpost.play.*
import kotlin.math.*
import org.junit.Assert.*
import org.junit.Test

class StarChoirTest {
    private fun Post.pass(seconds:Double){
        var left=seconds
        while(left>1e-6){
            val dt=min(.043,left)
            update(dt)
            left-=dt
        }
    }
    private fun Post.model(id:String)=toys.first{it.id==id}
    private fun Post.stay(i:Int){
        val dir=sign(i.toDouble()).toInt()
        repeat(abs(i)){assertTrue(ride.shift(dir));pass(2.03)}
        assertEquals(i,ride.stop)
    }
    private fun Post.deliver(i:Int){
        tap("house$i");pass(2.944)
        assertEquals(i,order.last())
    }
    @Test fun handReceivesOnlyItsOwnToyFromEveryStation(){
        val indices=intArrayOf(5,1,3,7,0)
        for(stop in -2..2){
            val p=Post()
            p.stay(stop)
            val i=indices[stop+2]
            val key=p.model("railGem$i")
            p.tap("house$i")
            for(k in 0..190)if(p.phase!=Phase.LAND)p.update(.013)
            assertEquals(Phase.LAND,p.phase)
            // Observe the toy after it materialises, before the .107 s flight.
            p.pass(.095)
            val from=(Town.mouths[i]+V(.0,.106,.032)-p.ride.origin)*Town.WORLD
            assertTrue(key.shown)
            assertTrue("return from $i at $stop",(key.p-from).length()<.0001)
            assertFalse(p.rail.pluck(i))
            p.pass(.273)
            assertTrue(-key.p.z in .58..(-from.z))
            assertFalse(p.rail.pluck(i))
            p.pass(.43)
            assertTrue(-key.p.z in .40.. .46)
            assertTrue(p.model("railCradle$i").shown)
            assertTrue(p.rail.pluck(i))
            p.pass(2.39)
            p.tap("house$i");p.pass(.279)
            assertEquals(listOf(i),p.order)
            assertTrue(-key.p.z<.55)
        }
    }
    @Test fun oppositeAntlersAnswerFromTwoWindowsWithoutChangingProgress(){
        val cues=mutableListOf<Pair<String,V>>()
        val p=Post {n,v,_,_-> cues+=n to v}
        listOf(7,0,2).forEach{p.deliver(it)}
        p.tap("railGem7");p.pass(.12);p.tap("railGem2");p.pass(.86)
        assertFalse(p.choir.paired)
        p.tap("railGem0");p.pass(.367);p.tap("railGem7");p.pass(1.44)
        assertFalse(p.choir.paired)
        cues.clear()
        p.tap("railGem0");p.pass(.196);p.tap("railGem7");p.pass(.852)
        assertTrue(p.choir.paired)
        assertTrue(p.model("musicString0").shown && p.model("musicString7").shown)
        assertFalse(p.model("snowDuet").shown)
        val replies=cues.filter{it.first=="glass"||it.first=="strings"}
        assertEquals(listOf("strings" to Town.mouths[0],"glass" to Town.mouths[7]),replies)
        p.pass(.412)
        assertTrue(p.model("snowDuet").shown)
        assertTrue(p.model("skyChime0").shown&&p.model("skyChime7").shown)
        assertEquals(listOf(7,0,2),p.order)
        assertEquals(3,p.sent)
        p.pass(1.012)
        assertFalse(p.choir.paired)
        assertTrue(p.toys.none{it.shown&&(it.id=="snowDuet"||it.id.startsWith("musicString")||it.id.startsWith("skyChime"))})
        p.tap("railGem7");p.tap("railGem0");p.pass(.571)
        assertTrue(p.choir.paired)
        p.reset();cues.clear();p.pass(2.21)
        assertFalse(p.choir.paired)
        assertTrue(cues.none{it.first=="glass"||it.first=="strings"})
    }
    @Test fun lastStarAppearsOnTheLastMeasureAndTheSameSkyCanReplay(){
        val p=Post();p.stay(2)
        val route=listOf(4,0,7,6,5,1,3,2)
        for(i in route)p.deliver(i)
        p.pass(2.49)
        for(room in listOf(.0,1.0)){
            p.choir.skyRoom=room
            p.tap(if(room==.0)"reply" else "tree");p.pass(1.02)
            assertTrue(p.inConcert)
            p.pass(Town.cueAt(5)+.284-p.songTime)
            val visible=p.toys.filter{it.shown&&it.id.startsWith("musicString")}.map{it.id}
            assertEquals(listOf("musicString4"),visible)
            p.pass(Town.cueAt(7)-.06-p.songTime)
            assertTrue((0..2).all{p.model("spiral$it").shown})
            assertFalse(p.model("winterCrown").shown)
            p.pass(.351)
            val star=p.model("winterCrown")
            assertTrue(star.shown)
            assertTrue(star.p.y>if(room>.5)3.05 else 1.49)
            assertEquals(7,p.measure)
            p.pass(3.18)
            assertFalse(p.inConcert)
            assertFalse(star.shown)
            assertTrue(p.toys.none{it.shown&&(it.id.startsWith("spiral")||it.id.startsWith("skyChime"))})
            assertEquals(route,p.order)
        }
    }
}
