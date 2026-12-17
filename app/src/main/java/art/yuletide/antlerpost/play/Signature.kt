package art.yuletide.antlerpost.play

import kotlin.math.*

/** Musical gestures only. No recorded audio. A complete four-note set can
 * be played by one hand or by two chords in the duet window. */
internal class Signature(private val post:Post) {
    data class Stroke(val house:Int,val delayMs:Int,val tone:Int){
        val start get()=START+delayMs*.001
        val speed get()=2.0.pow(tone/12.0)
    }
    companion object {
        const val START=10.53
        private val chord=intArrayOf(0,4,7,12,4,7,12,16)
        fun parse(raw:String):List<Stroke>{
            if(raw.length !in 1..60)return emptyList()
            val strokes=raw.split('.')
            if(strokes.size!=4)return emptyList()
            val notes=ArrayList<Stroke>(4)
            for(field in strokes){
                val a=field.split('-')
                if(a.size!=3)return emptyList()
                val h=a[0].toIntOrNull()?:return emptyList()
                val t=a[1].toIntOrNull()?:return emptyList()
                val tone=a[2].toIntOrNull()?:return emptyList()
                if(h !in 0..7||t !in 0..1090||tone !in chord)return emptyList()
                if(if(notes.isEmpty())t!=0 else t<=notes.last().delayMs)return emptyList()
                notes+=Stroke(h,t,tone)
            }
            return notes
        }
    }
    private val keys=IntArray(4)
    private val times=DoubleArray(4)
    private var last=-47.0
    var size=0;private set
    val age get()=post.time-last
    var reply=emptyList<Stroke>();private set
    private val beads=List(4){post.item("engraving$it","winterCrown")}
    private val glow=List(4){post.item("engraved$it","auraCoronet","engraving$it")}
    private val skips=List(4){post.item("replyLoop$it","auraOnset1")}
    private val trail=List(12){post.item("glowingPin$it","auraThread"+intArrayOf(1,2,5,6)[it/3])}
    fun clear(){
        last=-47.0;size=0;reply=emptyList()
    }
    fun plucked(i:Int){
        if(post.inConcert || post.phase !in listOf(Phase.READY,Phase.GIFT,Phase.TREE))return
        if(size==4){
            for(j in 0..2){keys[j]=keys[j+1];times[j]=times[j+1]}
            size--
        }
        keys[size]=i;times[size]=post.time;size++;last=post.time
    }
    fun score():String {
        if(size!=4){reply=emptyList();return ""}
        val offsets=DoubleArray(4)
        for(i in 1..3)offsets[i]=offsets[i-1]+(times[i]-times[i-1]).coerceIn(.165,.74)
        // Preserve the player's rhythm, fitting slow notes inside the last chord.
        val gain=min(1.0,1.09/offsets.last())
        reply=List(4){ j->Stroke(keys[j],(offsets[j]*gain*1000).roundToInt(),chord[post.rail.slot(keys[j])]) }
        return "~"+reply.joinToString("."){""+it.house+"-"+it.delayMs+"-"+it.tone}
    }
    fun paint(){
        val lead=post.ride.origin
        val travel=.546
        for(i in 0 until 4){
            beads[i].shown=false;skips[i].shown=false
            for(k in 0..2)trail[i*3+k].shown=false
            val stroke=reply.getOrNull(i)
            val final=post.inConcert&&stroke!=null
            if(!final && (post.inConcert || age>1.81 || i>=size || post.phase==Phase.FLY))continue
            val h=if(final)stroke!!.house else keys[i]
            val offset=if(final)post.songTime-stroke!!.start else post.time-times[i]
            if(offset<0.0)continue
            val end=lead+V((i-1.5)*.109,-.004+.034*sin(PI*i/3),-1.16)
            val from=Town.mouths[h]+V(.0,.064,.012)
            fun along(u:Double)=from.mix(end,u)+V(.0,.274*sin(PI*u),.078*sin(PI*u))
            val u=if(final)smooth(offset/travel) else 1.0
            val fade=if(final)1-smooth((post.songTime-12.28)/.735) else 1-smooth((age-.896)/.9)
            val here=along(u)
            val land=if(final)pulse(offset-travel,.397) else pulse(offset,.476)
            val scale=-here.z*fade*pop(offset/.112)*(.19+.115*land)
            beads[i].pose(here,spin(.0,.22*sin(6*offset),.319*sin(5*offset+i)),scale)
            glow[i].pose(Z,spin(z=offset),1.121+.491*land)
            if(final&&offset<travel+.16){
                val ring=pulse(offset,.42)
                skips[i].pose(from,spin(z=offset),.119*ring)
                for(k in 0..2){
                    val x=offset-.043*(k+1)
                    if(x !in .0..travel)continue
                    val pos=along(smooth(x/travel))
                    trail[i*3+k].pose(pos,identity,-pos.z*(1.11-.167*k)*sin(PI*x/travel))
                }
            }
        }
    }
}
