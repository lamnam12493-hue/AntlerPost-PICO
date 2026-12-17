package art.yuletide.antlerpost.play

/** Codes are stable. Only the three discovery bits are stored on the device.
 * The order of all eight players stays intact when auditioning a bonus encore. */
enum class Finale(val bit:Int,val title:String,val prefix:String,val emblem:String) {
    HEARTH(1,"炉边合唱","","暖炉"),
    AURORA(2,"极光来信","ice_","极光"),
    TRAIN(4,"午夜列车","run_","列车");

    fun next()=entries[(ordinal+1)%entries.size]
    fun part(j:Int) = if(j<4) "" else prefix
    fun times(j:Int)=when {
        j<4 || this==HEARTH -> Resonance.time[j]
        this==AURORA -> AltMusic.ice_time[j-4]
        else -> AltMusic.run_time[j-4]
    }
    fun pitches(j:Int)=when {
        j<4 || this==HEARTH -> Resonance.pitch[j]
        this==AURORA -> AltMusic.ice_pitch[j-4]
        else -> AltMusic.run_pitch[j-4]
    }
    fun lead(h:Int,j:Int)=if(j<4||this==HEARTH) Resonance.voice[h][j] else leads[h][j-4]
    fun answer(h:Int,j:Int)=if(j<4||this==HEARTH) Resonance.echo[h][j] else answers[h][j-4]
    fun band(j:Int)=if(j<4||this==HEARTH) Resonance.band[j] else bands[j-4]
    // Keep lookups off the per-frame path.
    private val leads by lazy { Array(8){h->Array(4){AltMusic.envelopes.getValue(prefix+"voice"+h+"bar"+(it+4))}} }
    private val answers by lazy { Array(8){h->Array(4){AltMusic.envelopes.getValue(prefix+"echo"+h+"bar"+(it+4))}} }
    private val bands by lazy { Array(4){AltMusic.envelopes.getValue(prefix+"band"+(it+4))} }
    companion object {
        const val ALL=7
        fun forHouse(i:Int)=when(i) {
            0,1,5->TRAIN
            2,4->HEARTH
            3,6,7->AURORA
            else->error("Unknown address")
        }
        /** Protect one still-dark house from a missing family on the assisted
         * route. Manually aimed throws always take priority over suggestions. */
        internal fun reserve(letters:List<Int>,collected:Int,previous:Finale?):Int {
            val missing=ALL and collected.inv()
            // After collection, alternate by the same three-way cycle as the
            // encore button. A fixed "anything but last" priority skips one ending.
            val wanted=when {
                missing!=0 -> missing
                previous!=null -> previous.next().bit
                else -> ALL
            }
            return priority.firstOrNull { it !in letters && (forHouse(it).bit and wanted)!=0 }
                ?: priority.firstOrNull { it !in letters && forHouse(it)!=previous }
                ?: priority.firstOrNull{it !in letters} ?: -1
        }
        private val priority=intArrayOf(6,5,2,7,1,4,3,0)
        /** Take the last representative of each family back onto the sleigh.
         * This always preserves the first player since every family has >=2 homes. */
        internal fun retained(route:List<Int>):List<Int>{
            require(route.size==8 && route.toSet()==(0..7).toSet())
            val recall=entries.map { ending->route.last{ forHouse(it)==ending } }
            return route.filter{ it !in recall }
        }
    }
}
