package art.yuletide.antlerpost

import art.yuletide.antlerpost.play.*
import org.junit.Assert.*
import org.junit.Test

class PostalTest {
    private fun Post.waitFor(seconds:Double) {
        var remaining=seconds
        while(remaining>.00001){
            val dt=minOf(remaining,.127)
            update(dt)
            remaining-=dt
        }
    }
    private fun Post.allLit(){
        repeat(8-order.size){tap();waitFor(2.87)}
        waitFor(3.07)
        assertEquals(Phase.GIFT,phase)
        tap("reply")
        waitFor(14.4)
        assertTrue(atRest && phase==Phase.TREE && !inConcert)
    }
    private fun Post.answer(keys:String){
        waitFor(5.5)
        assertEquals(SnowMail.Step.YOURS,mail.step)
        for(k in keys){tap("replyNote$k");waitFor(.306)}
        assertEquals(SnowMail.Step.DUET,mail.step)
        waitFor(4.7)
        assertEquals(SnowMail.Step.SENT,mail.step)
    }

    @Test fun anyStampCanGuideEvenBeforeItIsCollected(){
        for(f in Finale.entries){
            val p=Post()
            assertTrue(Dispatch.follow(f.ordinal).applyTo(p))
            val house=p.starGuide.house
            assertEquals(f,Finale.forHouse(house))
            p.tap("letterStar")
            assertTrue(p.atRest)
            repeat(7){
                assertNotEquals(house,p.assistTarget)
                p.tap();p.waitFor(2.91)
            }
            assertEquals(house,p.assistTarget)
            p.tap("letterStar")
            p.waitFor(5.55)
            assertEquals(house,p.order.last())
            assertEquals(0,p.stamps)
            p.tap("reply")
            p.waitFor(13.98)
            assertEquals(f,p.finale)
            assertEquals(f.bit,p.stamps)
            assertEquals(-1,p.starGuide.kind)
            assertFalse(Dispatch.listen(f.ordinal).applyTo(p))
        }
    }
    @Test fun manualOverrideRetargetsOrKeepsThePromiseForNextRound(){
        val p=Post()
        assertTrue(p.starGuide.request(1))
        for(i in listOf(6,7,3)){
            assertEquals(i,p.starGuide.house)
            assertTrue(Dispatch(i).applyTo(p))
            p.waitFor(3.0)
            assertEquals(i,p.order.last())
        }
        assertEquals(-1,p.starGuide.house)
        p.allLit()
        assertNotEquals(Finale.AURORA,p.finale)
        assertTrue(Dispatch.replayLastThree().applyTo(p))
        assertEquals(5,p.order.size)
        assertEquals(1,p.starGuide.kind)
        assertEquals(3,p.starGuide.house)
        p.allLit()
        assertEquals(Finale.AURORA,p.finale)
    }
    @Test fun savedRouteAgreesWithCluesAndPostConcertListening(){
        for(sequence in listOf("60473125","01234567","74631025")){
            for(theme in Finale.entries){
                val p=Post()
                p.restoreStamps(7);p.restoreBook(31,"$sequence:2")
                val named=StoryStar.choice(theme.ordinal,StoryStar.preview(p.order,p.bookmark))
                assertTrue(Dispatch.follow(theme.ordinal).applyTo(p))
                assertEquals(Finale.retained(sequence.map{it-'0'}),p.order)
                assertEquals(named,p.starGuide.house)
                p.allLit()
                assertEquals(named,p.order.last())
                val old=p.order.toList()
                assertTrue(Dispatch.listen(theme.next().ordinal).applyTo(p))
                assertFalse(Dispatch.visit().applyTo(p))
                assertFalse(Dispatch.follow(1).applyTo(p))
                assertEquals(old,p.order)
                assertEquals(theme.next(),p.finale)
                assertEquals(31,p.pals)
            }
        }
    }
    @Test fun mailProducesAReplyEvenWhenImprovisedAndNeverConsumesDeliveries(){
        val p=Post()
        p.tap("house6")
        assertFalse(Dispatch.mail(SnowMail.START).applyTo(p))
        assertFalse(Dispatch.visit().applyTo(p))
        p.waitFor(3.0)
        assertTrue(Dispatch.visit().applyTo(p))
        p.tap("postWing")
        assertEquals("063",p.mail.call.tune)
        assertFalse(Dispatch(5).applyTo(p))
        assertFalse(Dispatch.fresh().applyTo(p))
        assertFalse(p.begin())
        assertFalse(p.ride.shift(1))
        p.tap("house1")
        p.answer("063")
        assertTrue(p.mail.matched)
        assertEquals(1,p.mail.turn)
        val old=p.mail.saved
        p.mail.command(SnowMail.REPEAT);p.waitFor(4.2)
        assertEquals(old,p.mail.saved)
        p.tap("postWing")
        assertEquals("7115",p.mail.call.tune)
        p.answer("0000")
        assertFalse(p.mail.matched)
        assertEquals(2,p.mail.turn)
        assertEquals("0000",p.mail.previous!!.tune)
        p.tap("nose")
        assertTrue(p.atRest)
        assertEquals(listOf(6),p.order)
        assertEquals(0,p.stamps)
        assertEquals(0,p.pals)
        assertEquals(0,p.signature.size)
        p.reset()
        assertEquals("0000",p.mail.previous!!.tune)
    }
    @Test fun repeatedInputsHaveNoPenaltyAndTheHintWaitsForYou(){
        val p=Post()
        p.tap("paperStack")
        assertFalse(p.mail.command(SnowMail.START))
        p.tap("replyNote0")
        p.waitFor(3.0)
        assertEquals("",p.mail.answer)
        assertEquals(-1,p.mail.glowKey)
        p.waitFor(6.0)
        assertEquals(0,p.mail.glowKey)
        p.tap("replyNote0");p.tap("replyNote0")
        assertEquals("0",p.mail.answer)
        p.waitFor(6.0)
        assertEquals(6,p.mail.glowKey)
        assertTrue(p.mail.command(SnowMail.REPEAT))
        p.waitFor(4.8)
        assertEquals("",p.mail.answer)
        assertTrue(p.mail.command(SnowMail.LEAVE))
        assertEquals("",p.mail.saved)
    }
    @Test fun returnAddressUntrustedPhrasesAndPersistence(){
        val p=Post()
        for(bad in listOf("","00","703322","000","1234567","000000000000","01a432","00108<","1:002431","001121\n")){
            assertNull(BellSong.read(bad))
            assertFalse(p.mail.received(bad))
        }
        for(s in listOf("5:","0:006322","09:006322","1:1234","+1:006322","-1:006322","1000000:006322")){
            p.mail.restore(s)
            assertEquals("",p.mail.saved)
        }
        assertTrue(p.mail.received("006311"))
        assertTrue(p.mail.foreign)
        p.answer("153")
        val old=p.mail.saved
        val other=Post()
        other.mail.restore(old)
        assertEquals(p.mail.previous,other.mail.previous)
        assertTrue(other.mail.command(SnowMail.LAST))
        assertTrue(other.mail.replaying)
        other.waitFor(4.3)
        assertEquals(old,other.mail.saved)
        assertEquals(1,other.mail.turn)
        assertTrue(other.order.isEmpty())
    }


    @Test fun gestureDirectionsUseTheActualListenerSide(){
        val notes=mutableListOf<Pair<String,V>>()
        val p=Post{key,point,_,_->if(key.startsWith("railkey"))notes+=key to point}
        assertTrue(Dispatch.mail(SnowMail.START).applyTo(p))
        p.waitFor(5.0)
        assertEquals(listOf("railkey0","railkey6","railkey3"),notes.map{it.first})
        assertTrue(notes[0].second.x<0 && notes[1].second.x>0)
        repeat(3){i->p.ride.strike(if(i==0)0 else 1);p.waitFor(.19)}
        assertTrue(p.mail.matched)
        p.tap("nose")
        p.ride.strike(1);p.waitFor(.18);p.ride.strike(0)
        assertEquals(3,p.ride.motif)
        assertEquals(0,p.signature.size)
        notes.clear()
        p.tap("postWing")
        p.waitFor(4.9)
        assertTrue(notes[0].second.x<0 && notes[1].second.x>0 && notes[0].second.z>0)
    }
    @Test fun fiveFriendsKeepVaryingTheirReply(){
        var previous:BellSong?=null
        val letters=mutableSetOf<String>()
        for(n in 0..329){
            val s=BellSong.invitation(n,previous)
            assertEquals(n%5,s.voice)
            assertEquals(s,BellSong.read(s.code))
            assertEquals(s.gaps.length,s.tune.length-1)
            assertTrue(s.tune.length in 3..5)
            if(n>=5){
                assertEquals(previous!!.sides.last(),s.sides.first())
                assertFalse(s.sides.contains("000")||s.sides.contains("111"))
            }
            previous=s
            letters+=s.code
        }
        assertTrue(letters.size>240)
    }
    @Test fun theDeskListensAndThePartyCanBeRediscovered(){
        val cues=mutableListOf<String>()
        val p=Post{key,_,_,_->cues.add(key)}
        for(n in listOf(2,5,7,4,1)){
            p.tap("replyNote$n")
            p.waitFor(.183)
        }
        assertEquals("5741",p.mail.sample)
        p.tap("postScale")
        p.tap("warmCup")
        p.tap("warmCup")
        assertTrue(p.mail.partyAt<0)
        cues.clear()
        p.tap("quill")
        p.waitFor(2.22)
        assertEquals(listOf("railkey5","railkey7","railkey4","railkey1"),cues.filter{it.startsWith("railkey")})
        assertTrue(p.time-p.mail.partyAt<3.0)
        assertEquals(0,p.order.size)
        assertEquals(0,p.pals)
        assertEquals(0,p.stamps)
        p.waitFor(7.1)
        p.tap("quill");p.tap("postScale");p.tap("warmCup")
        assertEquals(p.time,p.mail.partyAt,.001)
    }
    @Test fun songBookSurvivesAnEncoreAndDoesNotReplaceTheCoda(){
        val music=mutableListOf<String>()
        val p=Post{key,_,_,_->music+=key}
        p.tap("postWing")
        p.answer("370")
        val saved=p.mail.saved
        p.tap("nose")
        p.tap("house2");p.waitFor(3.2)
        p.tap("house1");p.waitFor(3.22)
        repeat(2){
            assertTrue(Dispatch(2,1).applyTo(p))
            p.waitFor(2.35)
        }
        assertEquals(4,p.signature.size)
        music.clear()
        p.allLit()
        val concert=music.indexOfFirst{it.startsWith("concert")}
        assertTrue(concert>=0&&'~' in music[concert])
        assertEquals(listOf("railkey3","railkey7","railkey0"),music.drop(concert).filter{it.startsWith("railkey")})
        assertEquals(4,p.signature.reply.size)
        assertTrue(p.reprise())
        assertEquals(saved,p.mail.saved)
        assertEquals(5,p.order.size)
    }
    @Test fun themeLightsAreLocalAndFollowPhrases(){
        for(f in Finale.entries){
            val p=Post()
            p.starGuide.request(f.ordinal)
            p.tap("parcel");p.waitFor(2.8)
            assertEquals(1,p.lighting.pools.count{it>.01})
            repeat(7){p.tap();p.waitFor(3.05)}
            p.waitFor(3.0)
            p.tap("parcel")
            p.waitFor(9.29)
            val s=p.lighting
            assertEquals(1.0,s.bloom,.0001)
            assertEquals(f.ordinal,listOf(s.hearth,s.aurora,s.train).indexOfFirst{it>.98})
            assertTrue(s.pools.all{it in .0..1.0})
            val before=s.pools.copyOf()
            p.update(.0)
            assertTrue(before.contentEquals(s.pools))
            p.waitFor(5.5)
            assertEquals(.0,s.bloom,.00001)
            assertEquals(.0,s.stage,.00001)
            assertTrue(p.toys.none{it.id.startsWith("lakeLight")&&it.shown})
        }
    }
}
