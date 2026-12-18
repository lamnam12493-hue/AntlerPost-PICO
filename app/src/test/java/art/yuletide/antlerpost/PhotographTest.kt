package art.yuletide.antlerpost

import art.yuletide.antlerpost.play.*
import org.junit.Assert.*
import org.junit.Test

class PhotographTest {
    private fun Post.pass(t:Double){var left=t;while(left>0){update(minOf(.032,left));left-=.032}}
    private fun Post.toy(id:String)=toys.single{it.id==id}
    @Test fun oldPhotographsAndCheckpointsSurviveTheSkater() {
        val p=Post()
        p.restoreStamps(2)
        p.restoreBook(31,"01234567:2")
        p.pass(.33)
        assertEquals(5,p.mail.studio.picture)
        assertTrue(p.canResume)
        assertTrue(p.toy("runner").shown)
        val before=p.toy("runner").p
        assertTrue(p.findFriend(5))
        assertEquals(Town.RINK,p.seeking)
        p.pass(1.6)
        assertTrue((p.toy("runner").p-before).length()>.055)
        assertEquals(31,p.pals)
        p.tap("rink");p.pass(1.54)
        assertEquals(63,p.pals)
        assertTrue(p.toy("runner").shown)
        assertEquals(-1,p.lookingFor)
        assertEquals(6,p.mail.studio.picture)
        p.pass(3.0)
        assertTrue(p.canResume)
        assertTrue(p.reprise())
        assertEquals(5,p.order.size)
        assertEquals(6,p.mail.studio.picture)
    }
    @Test fun theFirstPictureIsNotAwardedForAnyFiveWhenOneOfTheOriginalsIsMissing(){
        val p=Post()
        p.restoreBook(62,"")
        assertEquals(5,p.palCount)
        assertFalse(p.hasPicture)
        assertFalse(p.bestFriends)
        p.tap("hare");p.pass(3.1)
        assertTrue(p.bestFriends)
    }
    @Test fun everyDrawerMovesAndKeepsItsOwnStar(){
        val p=Post();val album=p.mail.studio
        val lines=mutableSetOf<String>()
        for(i in listOf(6,5,4,2,0,1,3,7)){
            p.tap("replyNote$i");p.pass(.5)
            assertTrue(lines.add(p.mail.note))
            assertTrue(p.toy("ledgerDrawer$i").p.z<.51)
            assertTrue(p.toy("ledgerSecret$i").shown)
            assertTrue(p.toy("ledgerDone$i").shown)
            assertEquals(i==7,album.invited)
        }
        p.tap("replyNote7");p.pass(4.0)
        assertFalse(p.toy("ledgerSecret7").shown)
        assertEquals(8,p.toys.count{it.id.startsWith("ledgerDone")&&it.shown})
        assertTrue(p.order.isEmpty());assertEquals(0,p.pals)
        p.reset();assertTrue(album.invited)
        val q=Post();q.mail.studio.restore(album.journal)
        assertTrue(q.mail.studio.invited)
        assertFalse(q.mail.studio.printed)
    }
    @Test fun theHostRunsInAndOnlyAShutterGivesYouThePrint(){
        val sounds=mutableListOf<String>()
        val p=Post{key,_,_,_->sounds+=key};val s=p.mail.studio
        p.tap("camera");p.pass(1.4)
        assertFalse(p.toy("guestHost").shown)
        p.pass(5.0)
        assertFalse(s.printed)
        p.tap("postie");p.pass(2.9)
        assertTrue(s.invited);assertFalse(s.printed);assertEquals(0,p.pals)
        p.tap("camera");p.pass(1.11)
        val start=p.toy("guestHost").p
        assertTrue(p.toy("guestHost").shown)
        p.tap("camera");p.pass(1.84)
        assertTrue((p.toy("guestHost").p-start).length()>.22)
        assertFalse(s.printed)
        assertEquals(6,p.toys.count{it.id.startsWith("guestBody") && it.shown})
        p.pass(.66)
        assertEquals(7,s.picture);assertTrue(s.printed)
        p.pass(3.4)
        assertEquals(2,sounds.count{it=="snapphoto"})
        assertTrue(p.toys.none{it.id.startsWith("guest")&&it.shown})
        p.tap("replyNote2");p.pass(.04)
        assertEquals(Photograph.after[2],p.mail.note)
        val q=Post();q.mail.studio.restore(s.journal)
        assertEquals(7,q.mail.studio.picture)
        assertEquals(0,q.palCount)
    }
    @Test fun theBoxesAndToolsHaveRealPivotsAndNeverFireATownDelivery(){
        val p=Post()
        p.pass(.5)
        for(i in listOf(1,4,6,2,3,7,5,0)){
            val box=p.toy("ledgerBox$i")
            val start=box.p
            p.tap("giftBox$i");p.pass(.412)
            assertTrue((box.p-start).length()>.045)
            assertEquals(Photograph.slips[i],p.mail.note)
        }
        for((i,key) in listOf("warmCup","postScale","quill","paperStack").withIndex()){
            val prop=p.toy("ledgerTool$i")
            val start=prop.p
            p.tap(key);p.pass(.41)
            assertTrue((prop.p-start).length()>.003)
        }
        assertEquals(SnowMail.Step.CALL,p.mail.step)
        assertEquals(0,p.pals)
        assertEquals("",p.mail.saved);assertTrue(p.order.isEmpty())
    }
    @Test fun anActiveSongCannotStartAShootOrUnlockReadReceipts(){
        val p=Post()
        assertTrue(p.mail.received("53017415"))
        assertEquals("小企鹅",p.mail.sender)
        p.tap("camera");p.pass(5.0)
        assertFalse(p.mail.studio.posing)
        for(i in listOf(3,0,1,7)){p.tap("replyNote$i");p.pass(.33)}
        p.pass(4.0)
        assertEquals(SnowMail.Step.SENT,p.mail.step)
        assertEquals(0,p.mail.studio.journal)
        assertEquals("3017",p.mail.previous!!.tune)
        assertTrue(p.mail.command(SnowMail.LEAVE))
        assertTrue(p.atRest)
        assertNull(BellSong.read("63017415"))
    }
    @Test fun damagedOrInterruptedSavesDoNotGiveAFreePhoto(){
        val p=Post()
        for(value in listOf(-1,1024,512,513,Int.MAX_VALUE)){
            p.mail.studio.restore(value)
            assertFalse(p.mail.studio.printed)
        }
        p.mail.studio.restore(255)
        p.tap("camera");p.pass(1.2)
        p.reset();p.pass(3.1)
        assertFalse(p.mail.studio.printed)
        assertTrue(p.mail.studio.invited)
    }
    @Test fun aLampOrKnockGivesAHintWithoutTakingTheLetter() {
        val p=Post()
        val m=p.mail
        for((i,key) in listOf("porch0","porch1","brass").withIndex()){
            val old=m.studio.journal
            p.tap(key);p.pass(1.46)
            assertTrue(m.guiding)
            assertEquals(i,m.guideFrom)
            assertTrue(p.toy("ledgerScout").shown)
            assertEquals(old,m.studio.journal)
            assertFalse(m.studio.read(m.guideTo))
            val goal=m.guideTo
            p.tap("scout");p.pass(.11)
            assertEquals(goal,m.selected)
            assertTrue(m.studio.read(goal))
            assertFalse(m.guiding)
            assertFalse(p.toy("ledgerScout").shown)
        }
        m.studio.restore(255)
        p.pass(.81)
        p.tap("porch1");p.pass(1.12)
        assertEquals(-1,m.guideTo)
        p.tap("scout");p.pass(1.74)
        assertTrue(m.studio.waiting)
        assertFalse(m.command(SnowMail.START))
        p.pass(2.0)
        assertTrue(m.studio.printed)
        assertEquals(0,p.order.size)
        assertEquals(0,p.pals)
    }
    @Test fun aQuietLetterCanSendOnlyToItsOwnAddress(){
        val p=Post()
        val m=p.mail
        p.tap("replyNote3");p.pass(.58)
        assertEquals(3,m.selected)
        assertFalse(m.useAddress(4))
        assertTrue(p.order.isEmpty())
        assertTrue(m.useAddress(3))
        assertEquals(Phase.ASSIST,p.phase)
        assertFalse(m.useAddress(3))
        p.pass(5.0);assertEquals(listOf(3),p.order)
        p.tap("giftBox3");p.pass(.39)
        assertTrue(m.useAddress(3))
        assertTrue(p.repeated)
        p.pass(4.0);assertEquals(listOf(3),p.order)
        assertTrue(m.command(SnowMail.START))
        assertEquals(-1,m.selected)
        assertFalse(m.useAddress(3))
    }
    @Test fun allThreeBirdsReachTheSameFriendSlot(){
        for(b in listOf("robin","robin1","robin2")){
            val p=Post()
            p.pass(.79);p.tap(b);p.pass(2.99)
            assertEquals(16,p.pals)
            assertEquals(1,p.palCount)
            assertEquals(Town.BIRD,p.lastHit)
        }
    }
    @Test fun leavingWhileTheShutterCountsDownKeepsTheInvitationOnly(){
        val p=Post()
        val m=p.mail
        m.studio.restore(256)
        p.tap("camera");p.pass(1.57)
        p.tap("paperStack");p.tap("replyNote1");p.tap("quill")
        assertFalse(m.active)
        assertEquals(256,m.studio.journal)
        assertTrue(m.command(SnowMail.LEAVE));p.pass(3.7)
        assertFalse(m.studio.printed)
        assertEquals(256,m.studio.journal)
        assertFalse(m.studio.posing)
    }
}
