package art.yuletide.antlerpost.play

/** Both planar tools operate the same delivery state and sound engine as the town.
 * Commands are rechecked on the scene thread after the panels have closed. */
internal data class Dispatch(val house:Int, val partner:Int = -1) {
    companion object {
        fun findFriend(i:Int)=Dispatch(i,-4)
        fun fresh()=Dispatch(-1,-5)
        fun replayLastThree()=Dispatch(-1,-2)
        fun changeEnding()=Dispatch(-1,-3)
    }
    fun applyTo(post:Post):Boolean {
        if(partner == -4)return post.findFriend(house)
        if(this==fresh() && post.atRest && post.phase==Phase.TREE){post.reset();return true}
        if(this==replayLastThree())return post.reprise()
        if(this==changeEnding())return post.encore()
        if (!post.atRest || house !in 0..7) return false
        if (partner == -1) {
            if (post.lit[house] && !post.canRepeat()) return false
            if (!post.lit[house] && post.phase!=Phase.READY) return false
            post.tap("house$house")
            return true
        }
        val rail=post.rail
        if (!rail.canPlay(house) || !rail.canPlay(partner) ||
            (rail.slot(house)<4)==(rail.slot(partner)<4) || post.choir.pairAge<=1.554 ||
            rail.age<=.32 || rail.since(house)<.231 || rail.since(partner)<.231) return false
        return rail.pluck(house) && rail.pluck(partner) && post.choir.paired
    }
}
internal val Post.atRest get()=held.isEmpty() && (phase==Phase.READY || (phase==Phase.TREE && !inConcert))
