package art.yuletide.antlerpost.play

import kotlin.math.*

/** The same coordinates identify the physical landing, the highlighted object, and its sound. */
object Town {
    const val COUNT=8
    const val WORLD=Valley.MAG
    const val TREE=8
    const val CLOCK=9
    const val SNOW=10
    const val RINK=11
    const val TRAIN=12
    const val SKY=13
    const val EAVES=14 // + house index
    const val MAIL=22
    const val HARE=23
    const val FOX=24
    const val STAG=25
    const val CUB=26
    const val BIRD=27
    // Pond and skater share a delivery lane and one visit bit. Keep all
    // pre-skater saves and the original five friend bits in their old order.
    val animalTargets=listOf(HARE,FOX,STAG,CUB,BIRD,RINK)
    val animalKeys=listOf("hare","fox","fawn","cubby","robin","rink")
    const val FRIENDS=63
    const val EARLY_PICTURE=31
    fun animalIndex(target:Int)=animalTargets.indexOf(target)
    const val EXTRA_COUNT=13
    fun extra(a:Int)=when(a){
        in TREE..SKY -> a-COUNT
        in MAIL..BIRD -> 7+a-MAIL
        else -> 6
    }
    fun valid(a:Int)=a in 0..SKY||a in MAIL..BIRD
    const val STEP=.054
    const val SHORT=.012
    const val TICK=.46875
    const val END=25*TICK
    val homes=Valley.homes
    fun column(i:Int)=if(i<5)i-2 else i-6
    fun size(i:Int)=Valley.scales[i]
    fun mouth(i:Int)=homes[i]+V(.0,Valley.chimneys[i]*size(i),-.0011)
    val mouths=List(COUNT){mouth(it)}
    val evergreen=Valley.fir
    val clock=Valley.clock
    val rails=Valley.rail(Valley.station)
    val ice=Valley.pond
    val snow=V(.61,-.605,-1.287)
    fun spot(target:Int,x:Double,charge:Double):V=when(target){
        in 0 until COUNT->mouths[target]
        TREE -> evergreen+V(.028,.526,.164)
        CLOCK -> clock+spin(y=-.391)*V(.0,.574,.17)
        RINK->ice+V(-.013,.034,.0)
        TRAIN->rails+V(.0,.104,.013)
        SKY->V(x*.42,.727+.042*charge,-2.335)
        in MAIL..FOX->Valley.walkers[target-MAIL]+V(.0,.128,.0)
        in EAVES until EAVES+COUNT->{
            val i=target-EAVES
            val side=if(x>column(i))1.0 else -1.0
            val y=if(i==3).139 else if(i==6).301 else .259
            homes[i]+spin(y=Valley.turns[i])*V(Valley.offsets[i]+side*.119,y,.116)*size(i)
        }
        else->snow+V(.0,.045,.0)
    }
    /** Pass the short front edge to reach the chimneys. The lanes in between
     * are intentional: too short is a real object, not a failed throw. */
    fun choose(x:Double,p:Double,previous:Int):Int{
        val ix=x.roundToInt().coerceIn(-2,2)
        val close=abs(ix-x)
        val near=ix+2
        val far=ix+6
        val low=if(previous==near).030 else .037
        val high=if(previous in 0..4).102 else .098
        // Retain the indicated roof across a few mm of release tremor.
        if(previous in 0..4 && abs(x-column(previous))<.55 && p in .030..high)return previous
        if(previous in 5..7 && abs(x-column(previous))<.536 && p in .108.. .193)return previous
        // On the near shore the fox is left, the bridge ahead and the pond
        // to the right. The mountain railway requires the longest pull.
        if(p<low)return when{
            x< -.748->FOX
            x< .716->HARE
            x< 1.369->RINK
            else->SNOW
        }
        if(p>(if(previous==far).195 else .187)) return when{
            x< -1.425 -> TRAIN
            x< -.39 -> MAIL
            x> .98 -> BIRD
            else -> SKY
        }
        if(p<=high){
            if(abs(x)>2.42)return if(x<0)TREE else SNOW
            return if(close < if(previous==near).482 else .454)near else EAVES+near
        }
        if(x< -1.51)return TREE
        if(x>1.51)return CLOCK
        if(p<(if(previous==far).105 else .114))return when{
            x < -.88 -> CUB
            x in .198.. .833 -> STAG
            else -> EAVES+far.coerceIn(5,7)
        }
        return if(close<(if(previous==far).479 else .428)&&far in 5..7)far else EAVES+far.coerceIn(5,7)
    }
    fun pullPoint(i:Int):V {
        if(i<COUNT)return V(-column(i)*STEP,if(i<5)-.067 else -.143,.0)
        return when(i){
            TREE -> V(.108,-.143)
            CLOCK -> V(-.108,-.143)
            RINK -> V(-.057,-.026)
            TRAIN -> V(.102,-.203)
            MAIL -> V(.046,-.207)
            HARE -> V(-.021,-.029)
            SNOW -> V(-.098,-.027)
            FOX -> V(.114,-.031)
            STAG -> V(-.028,-.106)
            CUB -> V(.067,-.107)
            BIRD -> V(-.083,-.20)
            SKY -> V(.0,-.20)
            else->V(.0,-.029)
        }
    }
    fun cueAt(bar:Int)=if(bar==0)0.0 else (1+3*bar)*TICK
    val beats=listOf(
        listOf(.0,1.0,2.0,2.5,3.0,3.5),listOf(.0,1.0,2.0),
        listOf(.0,1.0,1.5,2.0,2.5),listOf(.0,1.0,2.0),
        listOf(.0,1.0,1.5,2.0,2.5),listOf(.0,1.0,2.0,2.5),
        listOf(.0,1.0,2.0),listOf(.0,1.79)
    )
}
