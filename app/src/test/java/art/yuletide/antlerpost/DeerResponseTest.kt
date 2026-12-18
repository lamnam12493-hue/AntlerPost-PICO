package art.yuletide.antlerpost

import art.yuletide.antlerpost.play.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class DeerResponseTest {
    private fun Post.runFor(seconds:Double) {
        var left=seconds
        while(left>1e-8){val dt=min(left,.025);update(dt);left-=dt}
    }
    private fun Post.find(id:String)=toys.first{it.id==id}
    private fun Post.until(state:Phase) {
        val start=time
        while(phase!=state && time-start<4.11)update(.01)
        assertEquals(state,phase)
    }
    @Test fun nosePlayChangesSidesThenSneezesOnceAndNeverMailsAnything(){
        val cues=mutableListOf<String>()
        val p=Post{a,_,_,_->cues.add(a)}
        with(p){
            runFor(.81)
            tap("nose");runFor(.18)
            assertTrue(find("iris0").shown&&find("eyelid1").shown)
            runFor(.11);tap("nose");runFor(.167)
            assertTrue(find("iris1").shown&&find("eyelid0").shown)
            assertTrue(find("paw0").p.y>find("paw1").p.y+.018)
            runFor(.175);tap("nose");runFor(.139)
            assertTrue(find("gasp").shown)
            runFor(.208)
            assertTrue(find("eyelid0").shown&&find("eyelid1").shown)
            assertTrue(toys.count{it.shown&&it.id.startsWith("noseFlake")}>=3)
            runFor(1.66)
            assertEquals(1,cues.count{it=="poof"})
            assertEquals(3,cues.count{it=="boop"})
            assertEquals(0,sent);assertTrue(order.isEmpty())
            assertEquals(0,pals);assertEquals(Phase.READY,phase)
            assertFalse(toys.any{it.shown&&it.id.startsWith("noseFlake")})
            tap("nose");runFor(.165)
            assertTrue(find("iris0").shown&&find("eyelid1").shown)
        }
    }
    @Test fun interruptingAnticipationOrCancellingAPullCannotFireAStrayEffect(){
        val audio=mutableListOf<String>()
        with(Post{k,_,_,_->audio.add(k)}){
            runFor(1.42)
            repeat(2){tap("nose");runFor(.291)}
            tap("nose");runFor(.108)
            assertTrue(grab("parcel"));move(V(.0,-.181,.056));runFor(.43)
            assertTrue(find("holdingBreath").shown)
            assertTrue(abs(find("deer").p.x)>.076)
            val start=parcelPosition
            letGo(true);runFor(.025)
            assertTrue((parcelPosition-start).length()<.012)
            runFor(.16)
            assertTrue(find("gasp").shown)
            runFor(.55)
            assertFalse(audio.any{it=="poof"||it=="send"})
            assertFalse(toys.any{it.shown&&it.id.startsWith("noseFlake")})
            assertTrue(order.isEmpty())
            assertTrue(find("smile").shown)
        }
    }
    @Test fun differentArrivalsHaveDifferentGreetingsWithTheSameFlightRules(){
        val keys=listOf("hare","fox","postie","snow","house6")
        for(key in keys)with(Post()){
            runFor(1.217);tap(key);until(Phase.FLY);runFor(.61)
            assertTrue(find("gasp").shown)
            assertFalse(find("smile").shown)
            assertTrue(find("iris0").shown&&find("iris1").shown)
            until(Phase.LAND);runFor(.057)
            assertFalse(find("smile").shown)
            runFor(.276)
            assertEquals(1,sent)
            when(key){
                "hare","postie"->assertTrue(find("eyelid1").shown&&find("iris0").shown&&find("paw0").p.y>find("paw1").p.y+.026)
                "fox"->assertTrue(find("eyelid0").shown&&find("iris1").shown&&find("paw1").p.y>find("paw0").p.y+.026)
                "snow"->assertTrue(find("noseFlake0").shown&&!find("smile").shown)
                else->assertTrue(find("smile").shown&&find("eyelid0").shown&&find("eyelid1").shown)
            }
            assertEquals(if(key=="house6")1 else 0,order.size)
            until(Phase.READY)
            assertFalse(toys.any{it.shown&&it.id.startsWith("noseFlake")})
            assertEquals(1,sent)
        }
    }
    @Test fun theEarsAnswerTheRungBellWithoutPuttingTheParcelInFlight(){
        with(Post()){
            runFor(1.57)
            tap("tug0");runFor(.135)
            assertTrue(find("earL").rot.z<-.111)
            assertTrue(find("iris0").p.x<-.037)
            runFor(.2)
            tap("tug1");runFor(.137)
            assertTrue(find("earR").rot.z>.111)
            assertTrue(find("iris0").p.x>-.032)
            assertEquals(Phase.READY,phase)
            assertEquals(0,sent);assertTrue(order.isEmpty())
        }
    }
    @Test fun eyesTrackThePlayersHandAtTheLidAndTheMovingTree(){
        with(Post()){
            for(i in "52137406"){
                tap("house$i");until(Phase.LAND)
                until(if(i=='6')Phase.GIFT else Phase.READY)
            }
            runFor(1.551)
            assertTrue(grab("replyLid"));move(V(.052,.032,.0));runFor(.144)
            assertTrue(find("gasp").shown)
            assertTrue(find("iris0").p.x>-.034)
            letGo(true);runFor(.64)
            assertTrue(find("smile").shown);assertEquals(Phase.GIFT,phase)
            tap("reply");until(Phase.TREE);runFor(2.36)
            assertTrue(grab("tree"))
            move(V(-1.161,.12,.0));runFor(.32)
            assertTrue(find("deer").rot.y<-.085)
            move(V(1.179,.09,.0));runFor(.32)
            assertTrue(find("deer").rot.y>.085)
            letGo();runFor(1.35)
            assertTrue(abs(find("deer").rot.y)<.057)
            assertEquals(8,sent)
            reset();runFor(.027)
            assertTrue(abs(find("deer").rot.y)<.058)
            assertFalse(toys.any{it.shown&&it.id.startsWith("noseFlake")})
        }
    }
}
