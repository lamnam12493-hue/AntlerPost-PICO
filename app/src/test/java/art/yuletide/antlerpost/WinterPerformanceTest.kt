package art.yuletide.antlerpost

import art.yuletide.antlerpost.play.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class WinterPerformanceTest {
    private fun Post.runFor(seconds:Double) {
        var left=seconds
        while(left>1e-8){val dt=min(left,.05);update(dt);left-=dt}
    }
    private fun Post.find(id:String)=toys.first{it.id==id}
    private fun Post.until(state:Phase,limit:Double=4.1) {
        val now=time
        while(phase!=state&&time-now<limit)update(.016)
        assertEquals(state,phase)
    }
    @Test fun antlersStayReachableAndACancelCannotBecomeAHit(){
        val game=Post()
        with(game){
            runFor(.82)
            assertTrue(grab("parcel"))
            move(V(.0,-.176,.055));runFor(.372)
            assertTrue(abs(find("deer").p.x-parcelPosition.x)>.06)
            assertTrue(find("holdingBreath").shown)
            val stretched=parcelPosition
            letGo(true);runFor(.023)
            assertEquals(Phase.READY,phase)
            assertEquals(0,sent)
            assertTrue((parcelPosition-stretched).length()<.01)
            runFor(.39)
            assertTrue((parcelPosition-Post.home).length()<.004)
            assertTrue(find("smile").shown)
            assertTrue(find("iris0").shown)
            assertFalse(find("eyelid0").shown)
            assertTrue(order.isEmpty())
            assertEquals(0,mail.garland.count)
        }
    }
    @Test fun onlyACleanShotHasASnapAndGazeRecovery(){
        val p=Post()
        with(p){
            runFor(1.27);tap("house6");until(Phase.FLY)
            runFor(.064)
            assertTrue(find("eyelid1").shown&&!find("iris1").shown)
            assertFalse(find("holdingBreath").shown)
            runFor(.239)
            assertTrue(find("iris1").shown&&!find("eyelid1").shown)
            assertTrue(find("gasp").shown)
            until(Phase.LAND);runFor(.345)
            assertEquals(listOf(6),order)
            assertTrue(find("eyelid0").shown)
            assertTrue(find("smile").shown)
            until(Phase.READY)
            runFor(.038)
            val first=parcelPosition.y
            runFor(.182)
            assertTrue(first-parcelPosition.y>.036)
            runFor(.526)
            assertEquals(1,sent)
            assertTrue(find("iris0").shown)
            tap("nose");runFor(.187)
            assertTrue(find("iris0").shown&&find("eyelid1").shown)
            assertEquals(1,sent)
        }
    }
    @Test fun eightLightsOneImpactAndNoStrayEffectsOnReset(){
        val sounds=mutableListOf<String>()
        val p=Post{s,_,_,_->sounds.add(s)}
        with(p){
            for(i in "52137406"){
                tap("house$i")
                until(if(i=='6')Phase.THANKS else Phase.READY)
            }
            sounds.clear()
            update(.375)
            assertTrue((0..7).count{ find("vaultGiftStar$it").shown }>=7)
            assertFalse(find("reply").shown)
            runFor(.619)
            assertTrue(find("vaultGiftStar").shown)
            runFor(.383)
            assertTrue(find("reply").shown&&find("returnHalo").shown)
            runFor(.361)
            assertTrue(returnBase.y<Post.received.y-.011)
            until(Phase.GIFT)
            assertEquals(1,sounds.count{it=="pluck"})
            assertEquals(1,sounds.count{it=="glass"})
            assertTrue(grab("replyLid"));move(V(.0,.047,.0));runFor(.044)
            assertTrue(find("replyLid").p.y>.071)
            letGo(true);runFor(.27)
            assertEquals(Phase.GIFT,phase)
            assertFalse(find("tree").shown)
            tap("reply");runFor(.27)
            assertTrue(find("tree").shown)
            assertTrue((0..7).count{find("tag$it").shown} in 1..3)
            assertFalse(find("topper").shown)
            until(Phase.TREE)
            assertTrue((0..7).all{find("tag$it").shown})
            assertTrue(find("topper").shown)
            assertEquals(1,sounds.count{it.startsWith("concert")})
            runFor(2.7)
            assertFalse(toys.any{it.shown&&it.id.startsWith("returnRay")})
            reset()
            assertFalse(find("reply").shown)
            assertFalse(toys.any{it.shown&&it.id.startsWith("vaultGift")})
            assertTrue(toys.all{it.p.sane()&&it.size.sane()})
        }
    }
    @Test fun movingSkaterCanBeFoundAgainAndIceClears(){
        val p=Post()
        p.tap("rink");p.until(Phase.LAND)
        val at=p.find("runner").p
        p.runFor(.833)
        assertTrue((p.find("runner").p-at).length()>.008)
        assertTrue(p.toys.any{it.id.startsWith("rinkDraw")&&it.shown})
        assertTrue(p.order.isEmpty())
        p.tap("rink");p.until(Phase.LAND);p.runFor(2.924)
        assertTrue(p.toys.count{it.shown&&it.id.startsWith("rinkDraw")}>=20)
        p.runFor(2.13)
        assertEquals(2,p.sent)
        assertEquals(1,p.palCount)
        assertFalse(p.toys.any{it.shown&&it.id.startsWith("rinkDraw")})
    }
    @Test fun callingSixFriendsByNameCanAdvanceTheInvitation(){
        val p=Post()
        for(i in 0..5){
            p.tap("rhyme$i");p.runFor(5.13)
            assertEquals(i,p.mail.voice)
            val call=p.mail.call
            for(j in call.tune.indices){
                if(j>0)p.runFor(call.gap(j-1))
                p.mail.side(BellSong.side(call.key(j)))
            }
            assertEquals((i+1)%6,p.mail.nextAnimal)
            assertTrue(p.mail.garland.sings(i))
            p.tap("toTown");p.runFor(.17)
            assertTrue(p.find("ledgerToken$i").shown)
        }
        assertEquals(4095,p.mail.garland.memory)
        p.reset();p.update(.754)
        assertEquals(4095,p.mail.garland.memory)
        p.tap("stocking");p.update(.15)
        assertTrue(p.mail.garland.performing)
        assertTrue(p.find("ledgerGold4").shown)
    }
}
