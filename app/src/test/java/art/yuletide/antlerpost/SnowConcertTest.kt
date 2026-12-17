package art.yuletide.antlerpost

import art.yuletide.antlerpost.play.*
import art.yuletide.antlerpost.content.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.math.abs

class SnowConcertTest {
    private fun Post.pass(seconds:Double){
        var s=seconds
        while(s>.00001){val step=minOf(.078,s);update(step);s-=step}
    }
    private fun Post.deliverRest(){
        while(order.size<8){
            val before=order.size
            val chosen=assistTarget
            tap("parcel");pass(2.83)
            assertEquals(chosen,order.last())
            assertEquals(before+1,order.size)
        }
        pass(2.73)
        assertEquals(Phase.GIFT,phase)
    }
    private fun Post.finish(){
        tap("reply");pass(2.0)
        assertTrue(inConcert)
        assertFalse(Dispatch.replayLastThree().applyTo(this))
        assertFalse(Dispatch.changeEnding().applyTo(this))
        pass(13.0)
        assertFalse(inConcert)
    }
    @Test fun completedAlbumKeepsAllThreeArrangementsInARotation(){
        val p=Post()
        p.restoreStamps(Finale.ALL)
        val endings=mutableListOf<Finale>()
        repeat(7){ round->
            p.deliverRest()
            p.finish()
            endings.add(p.finale)
            if(round>=2)assertEquals(Finale.entries.toSet(),endings.takeLast(3).toSet())
            if(round%4==3)p.tap("nose")
            else assertTrue(Dispatch.replayLastThree().applyTo(p))
        }
    }
    @Test fun manualPickCanOverruleTheReservedHouse(){
        val p=Post()
        p.restoreStamps(Finale.ALL)
        p.deliverRest();p.finish()
        assertTrue(Dispatch.replayLastThree().applyTo(p))
        val selected=p.reserved
        assertTrue(Dispatch(selected).applyTo(p));p.pass(3.5)
        assertEquals(selected,p.order.last())
        p.deliverRest();p.finish()
        assertNotEquals(Finale.forHouse(selected),p.finale)
    }
    @Test fun singleButtonFindsEveryEndingAndOpensAnEncore(){
        val p=Post()
        val found=mutableSetOf<Finale>()
        val first=mutableSetOf<Int>()
        repeat(3){
            p.deliverRest()
            first.add(p.order.first())
            val last=p.order.last()
            p.finish()
            assertEquals(Finale.forHouse(last),p.finale)
            assertTrue(found.add(p.finale))
            assertEquals(it+1,p.stampCount)
            val prior=p.order.toList()
            if(it<2){
                assertFalse(Dispatch.changeEnding().applyTo(p))
                p.tap("nose")
                assertTrue(p.order.isEmpty())
            }else{
                val ending=p.finale
                assertTrue(Dispatch.changeEnding().applyTo(p))
                assertTrue(p.inConcert)
                assertNotEquals(ending,p.finale)
                p.pass(13.7)
                assertEquals(prior,p.order)
                p.tap("tree")
                assertEquals(ending,p.finale)
            }
        }
        assertEquals(3,found.size);assertEquals(3,first.size)
    }
    @Test fun earnOnlyAfterListeningThenResendExactlyThree(){
        val p=Post()
        assertFalse(Dispatch.replayLastThree().applyTo(p))
        p.deliverRest();p.tap("reply");p.pass(8.47);p.tap("nose")
        assertEquals(0,p.stamps)
        p.deliverRest();p.finish()
        assertEquals(Finale.AURORA,p.finale)
        val lead=p.order.first()
        repeat(2){n->
            assertTrue(Dispatch.replayLastThree().applyTo(p))
            assertEquals(Phase.READY,p.phase)
            assertEquals(lead,p.order.first());assertEquals(5,p.order.size)
            assertEquals(5,p.lit.count{it})
            assertEquals(3,(0..7).filter{!p.lit[it]}.map{Finale.forHouse(it)}.toSet().size)
            assertFalse(Dispatch.replayLastThree().applyTo(p))
            p.pass(.98)
            assertEquals(5,(0..7).count{p.rail.canPlay(it)})
            p.deliverRest();p.finish()
            assertEquals(n+2,p.stampCount)
        }
        p.reset();assertEquals(7,p.stamps)
        val p2=Post();p2.restoreStamps(p.stamps or 256);assertEquals(3,p2.stampCount)
        assertTrue(p2.order.isEmpty())
    }
    @Test fun theCodaKnowsWhichSkyToShowAndWhenToLeave(){
        for((i,expected) in listOf("spiral0","feather0","nightMail0").withIndex()){
            val p=Post()
            val last=listOf(2,6,5)[i]
            for(k in (0..7).filter{it!=last}+last){p.tap("house$k");p.pass(3.03)}
            p.pass(2.47);p.tap("reply");p.pass(.91)
            assertEquals(Phase.TREE,p.phase)
            p.pass(4.95)
            val names=listOf("spiral0","feather0","nightMail0")
            assertTrue(p.toys.none{it.id in names && it.shown})
            p.pass(3.84)
            assertEquals(listOf(expected),p.toys.filter{it.id in names && it.shown}.map{it.id})
            assertTrue(p.toys.all{it.size.sane()&&it.p.sane()})
            p.pass(4.65)
            assertTrue(p.toys.none{it.id in names && it.shown})
        }
    }
    @Test fun identicalLeadInAllThreeMixesUntilBarFive(){
        val source=File("src/main/res/raw")
        val bank=Take.ids.associateWith{Take.pcm(File(source,it+".wav").readBytes())}
        val ms=listOf("21357406","21357406@1","21357406@4").map{key->
            Chamber(bank).apply{input(Cue("concert"+key))}}
        val buffers=List(3){ShortArray(Chamber.BLOCK*2)}
        val delta=LongArray(3)
        var empty=0L;var driving=0L
        repeat(1800){
            val sec=ms[0].head.toDouble()/Chamber.HZ
            for(i in ms.indices)ms[i].render(buffers[i],Listener())
            if(sec<Town.cueAt(4)-.01){
                assertTrue(buffers[0].contentEquals(buffers[1]))
                assertTrue(buffers[1].contentEquals(buffers[2]))
            }
            if(sec in 6.27..6.4){
                for(k in buffers[0].indices){
                    empty+=abs(buffers[0][k].toInt())
                    driving+=abs(buffers[2][k].toInt())
                }
            }
            for(i in 0..2)for(k in buffers[0].indices)delta[i]+=abs(buffers[i][k]-buffers[(i+1)%3][k])
        }
        assertTrue(delta.all{it>200000000})
        assertTrue("breath=$empty rail=$driving",empty*2<driving)
        assertTrue(ms.all{it.active==0})
    }
}
