package art.yuletide.antlerpost

import art.yuletide.antlerpost.play.*
import org.junit.Assert.*
import org.junit.Test

class DispatchTest {
    private fun Post.elapse(n:Int=80)=repeat(n){ update(.04) }
    @Test fun routeAndRepeatedListeningAreShared(){
        val p=Post()
        assertFalse(Dispatch(8).applyTo(p))
        assertTrue(Dispatch(6).applyTo(p))
        assertFalse(Dispatch(2).applyTo(p))
        p.elapse(103)
        assertTrue(Dispatch(6).applyTo(p))
        assertTrue(p.repeated)
        assertEquals(listOf(6),p.order)
        assertFalse(Dispatch(6,0).applyTo(p))
    }
    @Test fun unlockedOppositeNotesOnly(){
        val p=Post()
        for(i in listOf(4,2,1,7)){
            assertTrue(Dispatch(i).applyTo(p))
            p.elapse()
        }
        assertFalse(Dispatch(4,1).applyTo(p))
        assertFalse(Dispatch(4,4).applyTo(p))
        assertTrue(Dispatch(1,2).applyTo(p))
        assertTrue(p.choir.paired)
        assertFalse(Dispatch(4,7).applyTo(p))
        p.elapse()
        assertTrue(Dispatch(4,7).applyTo(p))
        assertEquals(listOf(4,2,1,7),p.order)
        p.reset()
        assertFalse(Dispatch(4,7).applyTo(p))
    }
    @Test fun noInterruptionDuringUnwrapOrFinale(){
        val p=Post()
        for(i in 7 downTo 0){
            assertTrue(Dispatch(i).applyTo(p));p.elapse()
        }
        p.elapse()
        assertEquals(Phase.GIFT,p.phase)
        assertFalse(Dispatch(1).applyTo(p))
        p.tap("reply");p.elapse()
        assertTrue(p.inConcert)
        assertFalse(Dispatch(7,6).applyTo(p))
        p.elapse(420)
        assertTrue(Dispatch(1).applyTo(p))
        assertEquals((7 downTo 0).toList(),p.order)
        assertTrue(Dispatch(3,2).applyTo(p))
    }
}
