package art.yuletide.antlerpost.play

import kotlin.math.*

/** The sleigh and two reindeer travel as a procession. Knees fold off-beat,
 * heads and bells follow the stride, traces meet the harness on every frame. */
class Parade(private val post:Post){
    private val carriage=post.item("santaRide")
    private val head=post.item("santaHead",parent="santaRide")
    private val eyes=post.item("santaEyes",parent="santaHead")
    private val wave=post.item("santaArm",parent="santaRide")
    private val deer=List(2){post.item("courser$it","courser","santaRide")}
    private val faces=List(2){post.item("steed$it","courserHead","courser$it")}
    private val thigh=List(8){post.item("upper$it","upperLeg"+((it%4)/2),"courser"+(it/4))}
    private val hooves=List(8){post.item("hoof$it","lowerLeg","upper$it")}
    private val lines=List(4){post.item("trace$it","rein","santaRide")}
    private val blaze=List(2){post.item("noseLight$it","auraOrb2","steed$it")}
    private val glints=List(9){post.item("sleighTrail$it","santaGlint")}
    private val light=post.item("paradeLight","auraOrb0","santaRide")
    private fun course(u:Double):V{
        val phase=u*PI
        val z=2.494-.621*sin(phase)
        return V((u-.5)*6.88-.373,z*(.233+.031*sin(5*phase+.19)+.044*abs(cos(phase))),-z)
    }
    private fun reins(i:Int,a:V,b:V){
        val d=b-a
        lines[i].pose3(a.mix(b,.5),alongX(d),V(d.length(),.536+.044*sin(5.78*post.time+i),1.0))
    }
    fun pose(){
        // The friends own the opening measures. Give the sleigh a clear sky
        // for the tree finale instead of flying through their heads.
        val leadIn=if(post.pals==0).0 else 5.197
        if(!post.inConcert || post.songTime<leadIn || (post.pals!=0 && post.finale!=Finale.HEARTH)){
            carriage.shown=false
            for(g in glints)g.shown=false
            return
        }
        val t=post.songTime-leadIn
        val finish=if(post.finale==Finale.HEARTH)Town.END+1.25-leadIn else Town.cueAt(4)+.097
        val u=(t/finish).unit()
        val gait=2*PI*t/(Town.TICK*1.621)
        val yaw=-.274*cos(PI*u)
        val pitch=.121*cos(PI*5*u)
        val hang=sin(t*PI*2/(4.0*Town.TICK))
        val size=1.336*pop(u/.079)*(1-smooth((u-.962)/.038))
        carriage.pose(course(u),spin(-.062+.035*hang,yaw,pitch+.017*sin(gait)),size)
        val hello=smooth((t-3.019)/1.713)*(1-smooth((t-8.579)/1.877))
        val wink=max(.061,1-.972*max(pulse(t-5.684,.216),pulse(t-8.731,.179)))
        head.pose(V(.038,.165+.006*cos(gait-.82),.012),spin(-.03+.068*sin(gait-.316)+.078*hello,.71-.628*hello,-.064+.133*hang))
        eyes.pose3(V(.0,.004,.0634),identity,V(1.0,wink,1.0))
        wave.pose(V(-.016,.108,.056),spin(.114+.117*hello,.18,.535+.882*(1-hello)+.432*hello*sin(8.683*t)))
        light.pose(V(.161,.092,.031),identity,6.776+.58*hang)
        for(i in 0..1){
            val a=gait+i*1.469
            val p=V(.405+i*.332+.0059*sin(a),-.014+.022*cos(a)+.028*i+.011*sin(2.056*t+i),if(i==0).026 else -.034)
            val q=spin(.036*sin(a),-.144-.035*sin(a),.133*sin(a-.687))
            deer[i].pose(p,q,1.034)
            faces[i].pose(V(.076,.096+.005*sin(a),0.0),spin(.089+.074*cos(a),1.166-.335*hello+.12*sin(t+i),.034*hang))
            blaze[i].pose(V(.0,-.005,.081),identity,3.625+.514*sin(a))
            for(k in 0 until 4){
                val j=i*4+k
                val side=if(k%2==0)-1 else 1
                val front=if(k<2)1 else -1
                val stride=a+(if(k>1)2.28 else .08)+side*.51
                val ext=.86*sin(stride)+.21*front
                val fold=if(k<2)-.55-.581*cos(stride-.025) else .39+.474*cos(stride+.12)
                thigh[j].pose(V(front*.046,-.013,side*.024),spin(y=.075*side,z=ext))
                hooves[j].pose(V(.0,-.043,.0),spin(z=fold))
            }
        }
        fun hitch(i:Int,x:Double,s:Int):V=deer[i].p+deer[i].rot*V(x,.008,s*.046)
        for(i in 0..1){
            val s=i*2-1
            reins(i,V(.171,.045,s*.066),hitch(0,-.031,s))
            reins(2+i,hitch(0,.059,s),hitch(1,-.031,s))
        }
        for(i in glints.indices){
            val h=u-(i+1)*.0127
            glints[i].pose(course(h)+V(-.184*size,.026*sin(t*5.23+i)-.013*i,.074*sin(i*4.28)),spin(z=pitch+.084*cos(gait+i)),
                size*(1.33-.134*i),h>.0&&h<.966)
        }
    }
}
