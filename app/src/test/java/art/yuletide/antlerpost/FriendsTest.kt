package art.yuletide.antlerpost

import art.yuletide.antlerpost.play.*
import org.junit.Assert.*
import org.junit.Test

class FriendsTest {
    private fun Post.skip(t:Double) { var r=t; while(r>0){update(minOf(.1,r)); r-=.1} }
    private val keys=listOf("hare","fox","fawn","cubby","robin","rink")
    private fun Post.finish(){
        while(order.size<8){tap();skip(3.0)}
        skip(2.0);assertEquals(Phase.GIFT,phase)
        tap("reply");skip(15.0)
        assertTrue(atRest)
    }
    @Test fun aHintIsNotAFindAndDoesNotSpendAParcel() {
        val p=Post()
        p.tap("house6");p.skip(3.5)
        assertFalse(p.findFriend(-1));assertFalse(p.findFriend(6))
        assertTrue(p.findFriend(3));p.skip(2.4)
        assertEquals(Town.CUB,p.seeking)
        assertEquals(0,p.pals)
        p.tap("cubby");p.skip(.39)
        assertEquals(0,p.pals)
        p.skip(2.4)
        assertEquals(8,p.pals);assertEquals(-1,p.seeking)
        assertEquals(listOf(6),p.order)
        p.tap("cubby");p.skip(3.0)
        assertEquals(1,p.palCount)
        p.tap("postie");p.skip(3.0)
        assertEquals(1,p.palCount)
        p.tap("clock");p.skip(3.0)
        assertEquals(1,p.palCount)
    }
    @Test fun allAnimalsAcrossDifferentRoundsAreOnePermanentReward(){
        val p=Post()
        keys.forEachIndexed{i,k->
            if(i==2) p.reset()
            assertTrue(p.findFriend(i))
            p.tap(k);p.skip(3.0)
            assertEquals(i+1,p.palCount)
            assertEquals(i==5,p.bestFriends)
            assertTrue(p.order.isEmpty())
        }
        assertEquals(63,p.pals)
        p.finish()
        assertTrue(p.reprise());assertTrue(p.bestFriends)
        assertEquals(5,p.order.size)
        p.finish()
        p.tap("nose");assertTrue(p.order.isEmpty());assertTrue(p.bestFriends)
        val q=Post()
        q.restoreStamps(p.stamps);q.restoreBook(p.pals,p.bookmark)
        assertTrue(q.bestFriends);assertEquals(2,q.stampCount)
        assertTrue(q.canResume);assertTrue(q.reprise());assertEquals(5,q.order.size)
        q.finish();assertEquals(3,q.stampCount)
    }
    @Test fun realThrowsAndFriendHintsRespectTheActualLanding(){
        val p=Post()
        for(i in 0..5) {
            assertTrue(p.findFriend(i))
            assertTrue(p.begin())
            p.pull(Town.pullPoint(Town.animalTargets[i]))
            p.release(true);p.skip(.4);assertEquals(i,p.palCount)
            assertTrue(p.begin());p.pull(Town.pullPoint(Town.animalTargets[i]))
            assertEquals(Town.animalTargets[i],p.target)
            p.release();p.skip(2.7)
            assertEquals(i+1,p.palCount)
        }
    }
    @Test fun savedGamesMustBeValidAndNeverReplaceAnOngoingDelivery(){
        val p=Post()
        p.restoreStamps(2)
        for(s in listOf("",":","01234367:2","0123456X:2","01234567:3","01234567:4","01234567:2:","01234567")) {
            p.restoreBook(-1,s);assertFalse(p.canResume);assertFalse(p.reprise())
        }
        p.restoreBook(64,"01234567:2")
        assertEquals(0,p.pals);assertTrue(p.canResume)
        p.tap("house2");assertFalse(p.reprise());assertFalse(p.findFriend(1))
        p.skip(3.1);assertFalse(p.reprise());assertEquals(listOf(2),p.order)
        p.reset();assertTrue(p.reprise());assertEquals(listOf(0,1,2,3,6),p.order)
        assertFalse(p.reprise())
    }
    @Test fun recoverLastConcertButNeverAwardBeforeItEnds(){
        val p=Post()
        p.finish()
        val mark=p.bookmark
        assertTrue(mark.isNotEmpty())
        assertTrue(p.reprise())
        repeat(3){p.tap("parcel");p.skip(3.0)}
        p.skip(2.9);p.tap("reply");p.skip(7.7);p.tap("nose")
        assertEquals(mark,p.bookmark);assertEquals(1,p.stampCount)
        val q=Post()
        q.restoreStamps(p.stamps)
        q.restoreBook(p.pals,mark);assertTrue(q.reprise());q.finish()
        assertEquals(2,q.stampCount)
        q.tap("robin");q.skip(.04);assertEquals(1,q.palCount)
        assertEquals(8,q.order.size)
    }
    @Test fun onlyOurFriendsJoinAndTheyLeaveBeforeTheSkyChanges(){
        for(bits in listOf(0,1,6,8,10,16,29,31,32,48,63)){
            val p=Post()
            p.restoreBook(bits,"")
            repeat(8){p.tap();p.skip(3.15)}
            p.skip(2.0);p.tap("reply");p.skip(4.19)
            fun visible(n:String)=p.toys.first{it.id==n}.shown
            for(i in 0..5)assertEquals(bits and (1 shl i)!=0,visible("guestBody$i"))
            assertEquals(bits==0,visible("santaRide"))
            p.skip(3.2)
            assertTrue(p.toys.filter{it.id.startsWith("guest")}.none{it.shown})
            p.skip(9.5)
            assertEquals(1,p.stampCount)
            assertEquals(bits,p.pals)
            p.reset();assertFalse(visible("guestBody0"))
        }
    }
    @Test fun controlsAndLocationsNeverAwardFriendsByThemselves(){
        val p=Post()
        for(key in listOf("nose","house1","house4","house5","house3","house6","house7","clock","spruce","postie")){
            p.tap(key);p.skip(3.1)
        }
        assertEquals(0,p.palCount)
        assertTrue(Dispatch.findFriend(0).applyTo(p))
        assertFalse(Dispatch.fresh().applyTo(p))
        p.stopFinding();assertEquals(-1,p.seeking)
        p.finish();assertTrue(Dispatch.fresh().applyTo(p))
        assertTrue(p.order.isEmpty());assertEquals(1,p.stampCount)
    }
}
