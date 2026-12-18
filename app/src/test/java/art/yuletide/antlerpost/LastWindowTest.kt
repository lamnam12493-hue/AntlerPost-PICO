package art.yuletide.antlerpost

import art.yuletide.antlerpost.play.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class LastWindowTest {
    private fun Post.elapse(seconds:Double){
        var left=seconds
        while(left>.000001){
            val dt=minOf(left,.089)
            update(dt)
            left-=dt
        }
    }
    private fun Post.resumeAtSix(extra:Int=4,save:String="52137406:2"){
        restoreStamps(7)
        restoreBook(0,save)
        assertTrue(reprise())
        elapse(.52)
        tap("house$extra");elapse(3.3)
        assertEquals(6,order.size)
    }
    private fun Post.takeAim(now:Int){
        if(phase==Phase.READY)assertTrue(begin())
        pull(ride.pull(now))
        assertEquals(now,target)
    }
    private fun Post.finish(){
        while(order.size<8){
            assertEquals(Phase.READY,phase)
            tap();elapse(3.4)
        }
        elapse(3.4);assertEquals(Phase.GIFT,phase)
        tap("reply");elapse(14.5);assertEquals(Phase.TREE,phase)
    }
    @Test fun theOnlyRemainingWindowAlwaysOwnsTheForecast(){
        for(now in 0..7)for(last in 0..7){
            if(now==last)continue
            val route=(0..7).filterNot{it==now||it==last}
            assertEquals(last,StoryStar.lastAfter(route,now))
            assertEquals(-1,StoryStar.lastAfter(route,route.first()))
            assertEquals(-1,StoryStar.lastAfter(route.take(5),now))
            assertEquals(-1,StoryStar.lastAfter(route+now,last))
            val action=StoryStar.button(route,now)
            if(Finale.forHouse(last)==Finale.forHouse(now))assertEquals("先送这里",action)
            else assertTrue(action.contains(Finale.forHouse(last).emblem))
        }
    }
    @Test fun seventhDeliveryIsAReversibleChoiceWithOrWithoutTheStoryStar(){
        for(now in listOf(0,6)){
            val p=Post();p.resumeAtSix()
            assertEquals("521374",p.order.joinToString(""))
            assertTrue(p.starGuide.request(Finale.AURORA.ordinal))
            val saved=p.bookmark
            p.takeAim(now)
            p.elapse(.08);assertEquals(-1,p.starGuide.remaining)
            p.elapse(.12);assertEquals(6-now,p.starGuide.remaining)
            assertTrue(p.starGuide.forecast.contains(if(now==0)"极光" else "列车"))
            p.takeAim(6-now);assertEquals(-1,p.starGuide.remaining)
            p.elapse(.17);assertEquals(now,p.starGuide.remaining)
            p.takeAim(4);p.elapse(.23);assertEquals("",p.starGuide.forecast)
            p.takeAim(now);p.elapse(.31);p.release(true);p.elapse(.12)
            assertTrue(p.toys.none{it.id.startsWith("lastWindow")&&it.shown})
            assertEquals(6,p.order.size);assertEquals(saved,p.bookmark)
            assertEquals(6,p.starGuide.house);assertEquals(0,p.assistTarget)
            p.takeAim(now);p.elapse(.17);p.release();p.elapse(3.2)
            assertEquals(now,p.order.last());assertEquals(6-now,p.assistTarget)
            assertEquals(if(now==6)-1 else 6,p.starGuide.house)
            p.finish()
            assertEquals(if(now==0)Finale.AURORA else Finale.TRAIN,p.finale)
            val route=p.order.toList()
            assertTrue(p.hearStamp(Finale.HEARTH.ordinal))
            assertEquals(Finale.HEARTH,p.finale);assertEquals(route,p.order)
        }
    }
    @Test fun sameSkyNamesTheLastSoloistAndReassignsTheStar(){
        val p=Post()
        for(i in "521304"){p.tap("house$i");p.elapse(3.10)}
        assertEquals("521304",p.order.joinToString(""))
        p.starGuide.request(1)
        p.takeAim(6);p.elapse(.23)
        assertTrue(p.starGuide.forecast.contains("星灯铺压轴"))
        assertFalse(p.starGuide.forecast.contains("极光"))
        p.release();p.elapse(3.1)
        assertEquals(7,p.starGuide.house)
        assertEquals(7,p.assistTarget)
        p.finish();assertEquals(Finale.AURORA,p.finale)
    }
    @Test fun whenTheUserLetsGoEarlyTheAutomaticCourierKeepsItsPlan(){
        val p=Post();p.resumeAtSix()
        val next=p.assistTarget
        p.takeAim(6-next);p.elapse(.2);p.release(true)
        p.tap();p.elapse(3.12);assertEquals(next,p.order.last())
        p.finish();assertEquals(6-next,p.order.last())
    }
    @Test fun positionAndFriendCountDoNotAlterTheShutterOrAwardOtherStamps(){
        for(stop in listOf(-2,0,2))for(friends in listOf(0,31,63))for(method in 0..2){
            val p=Post();p.restoreBook(friends,"")
            val s=p.mail.studio
            repeat(abs(stop)){assertTrue(p.ride.shift(stop/2));p.elapse(3.17)}
            assertEquals(stop,p.ride.stop)
            if(method==1){p.tap("postie");p.elapse(3.35)}
            if(method==2)repeat(8){p.tap("replyNote$it");p.elapse(.13)}
            assertEquals(method!=0,s.invited)
            p.tap("camera");p.elapse(.47)
            assertTrue(p.toys.single{it.id=="ledgerInvitation"}.shown)
            p.elapse(2.10)
            val host=p.toys.single{it.id=="guestHost"}
            assertEquals(method!=0,host.shown)
            if(s.invited)assertEquals(-.016,host.p.x-p.ride.origin.x,.001)
            assertFalse(s.printed)
            p.elapse(.555);assertFalse(s.printed)
            p.elapse(.079);assertEquals(method!=0,s.printed)
            p.elapse(2.98);assertFalse(s.posing)
            val previous=s.journal
            p.tap("camera");p.elapse(6.24)
            assertEquals(previous,s.journal)
            assertEquals(friends,p.pals);assertEquals(0,p.stamps);assertTrue(p.order.isEmpty())
        }
    }
    @Test fun theOpeningPreservesShortAnswersAndScalesOnlyLongOnes(){
        val phrase=BellSong.read("006344")!!
        assertEquals(1.0,phrase.pickupScale(),.0001)
        for(i in 2..4)for(g in listOf("0000","0135","7764","7777")){
            val song=BellSong(0,"06375".take(i+1),g.take(i))
            val raw=g.take(i).indices.sumOf{song.gap(it)}
            assertEquals(minOf(raw,1.5),raw*song.pickupScale(),.00001)
        }
    }
    @Test fun theThreeNotesComeFromTheSameSidesAndFallInsideTheOpeningBar(){
        val hits=mutableListOf<Triple<String,Double,Double>>()
        lateinit var p:Post
        p=Post{key,at,_,_->if(key.startsWith("railkey"))hits+=Triple(key,p.songTime,at.x)}
        p.mail.restore("1:006344");p.resumeAtSix()
        p.finish()
        assertEquals(listOf("railkey0","railkey6","railkey3"),hits.map{it.first})
        assertEquals(listOf(true,false,false),hits.map{it.third<0})
        for(i in 1..2)assertEquals(.46875,hits[i].second-hits[i-1].second,.028)
        assertTrue(hits.last().second<Town.cueAt(1))
        assertEquals("1:006344",p.mail.saved)
        assertEquals(0,p.signature.size)
    }
}
