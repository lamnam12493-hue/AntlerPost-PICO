package art.yuletide.antlerpost.play

import kotlin.math.*

/** Nothing on this table is painted into the cabinet. Each coloured handle,
 * present and writing tool has a pivot on the sleigh, even at the far stops. */
internal class DeskTricks(private val p:Post, private val m:SnowMail){
    private fun make(name:String,shape:String)=p.item("ledger"+name,shape)
    private val drawers=List(8){make("Drawer$it","pullout$it")}
    private val stamps=List(8){make("Done$it","focus")}
    private val objects=List(8){make("Secret$it",if(it==4)"token4" else "mechanism$it")}
    private val boxes=List(8){make("Box$it","deskBox$it")}
    private val tools=listOf("deskCup","deskScale","deskPen","deskPaper","boxCamera").mapIndexed{i,s->make("Tool$i",s)}
    private val wink=List(5){make("Wink$it",if(it%2==0)"glintAmber" else "glintMint")}
    private val gleam=make("Finder","auraOrb0")
    private val flutter=make("Invitation","flyingLetter")
    private val flash=make("Click","auraOrb0")
    private val burst=List(11){make("Snap$it",when(it%3){0->"glintAmber";1->"glintRose";else->"glintMint"})}
    private val toolAt=listOf(SnowMail.cup,SnowMail.weight,SnowMail.pen,SnowMail.paper,Photograph.camera)
    private val guide=make("Scout","robin")
    private val wings=List(2){p.item("ledgerScoutWing$it","robinWing","ledgerScout")}
    private val crumbs=List(5){make("Speck$it",if(it%2==0)"glintAmber" else "glintMint")}
    private val glow=List(2){make("Lantern$it","auraOrb0")}
    private val perch=make("Perch","auraOrb0")
    private val studio=m.studio
    private val face=spin(y=PI)
    private val t get()=p.time
    private fun drawers(){
        for(i in 0..7){
            val age=t-studio.lastRead
            val read=studio.read(i)
            val choice=studio.lastSlot==i && !m.active && !studio.posing && !p.inConcert
            val amount=if(choice)pop(age/.39)*(1-smooth((age-3.05)/.54)) else .0
            val press=m.popAt(i)
            val at=SnowMail.shelf(i)+V(.0,-.044,-.012-.055*amount-.009*press)
            drawers[i].pose(at)
            val seal=at+V(.0,-.002,-.013)
            stamps[i].pose(seal,face*spin(z=.14*cos(3*t+i)),1.247+.21*press+.23*amount,read&&!m.active)
            val dt=if(i==studio.lastBox)t-studio.packageAt else 100.0
            val open=pulse(dt,.85)
            boxes[i].pose(SnowMail.boxes[i]+V(.0,.033*open,-.064*open),
                spin(.251*open,.203*open+.083*cos(i*3.826),.225*open*sin(9*dt)+.029*sin(i*2.35+.873)))
            if(amount<=.001){objects[i].shown=false;continue}
            // Each miniature acts out a different part of the same surprise.
            val a=age*5
            val wave=sin(a)
            val twirl=smooth((age-.31)/1.41)
            val travel=when(i){
                0->V(.008*wave,.023*abs(wave),.0)
                1->V(.024*wave,.014*cos(a*2),-.013*wave)
                2->V(.017*wave,.01*abs(wave),.0)
                3->V(.035*wave,.008*cos(a),.0)
                4->V(.012*cos(a),.015*abs(wave),.0)
                5->V(.004*sin(a*3),.004*cos(a*3),.0)
                6->V(.023*cos(a),.017*wave,-.017*sin(a))
                else->V(.0,.014+.021*cos(3*age),.0)
            }
            val tilt=spin(.08,.0,.0)
            val q=when(i){
                0->spin(z=.181*wave)
                1->spin(x=.27*cos(2*a),z=.317*wave)
                2->spin(z=.56*wave)
                3->spin(y=2*PI*twirl,z=.24*wave)
                4->spin(z=2*PI*twirl)
                5->spin(y=.25*wave,z=.118*sin(a*3)-.302)
                6->spin(y=.441*cos(a),z=2*PI*twirl)
                else->spin(z=.39*wave,y=.454*wave)
            }
            val size=when(i){6->.741;1,2->.881;5,3->.969;else->1.103}
            val center=at+V(.0,.046+.027*amount,-.079*amount)+travel*amount
            objects[i].pose(center,face*tilt*q,size*amount)
        }
    }
    private fun workbench(){
        for(i in tools.indices){
            val dt=m.sinceProp(i)
            val beat=pulse(dt,if(i==2)1.47 else .79)
            val bob=if(i==4&&studio.waiting).5+.5*cos(studio.age*PI*2) else .0
            val tilt=when(i){
                0->spin(-.17*beat,.19*beat,-.21*beat)
                1->spin(x=.203*beat*sin(dt*19))
                2->spin(z=.71*beat*sin(dt*7.0))
                3->spin(.27*beat,-.23*beat)
                else->face*spin(-.123*beat,.147*beat,.073*bob)
            }
            val move=V(.0,(if(i==1).006 else .022)*beat+.006*bob,-.012*beat)
            tools[i].pose(toolAt[i]+move,tilt)
            val fav=i==4 && studio.invited && !studio.printed
            val phase=if(fav)t%2.01 else (t+1.41*i)%7.05
            val winkSize=pulse(phase,.807)
            val hint=toolAt[i]+V(.016*cos(4*phase),if(i==2).038 else .028,-.034)
            wink[i].pose(hint,face*spin(z=phase*2.91),winkSize*(if(fav).725 else .432),!m.active&&!studio.posing)
        }
        val camera=Photograph.camera
        val call=studio.invited&&!studio.printed&&!studio.posing&&!m.active
        val click=t-studio.started-Photograph.CLICK
        val bloom=if(click in .0.. .44)sin(PI*(click/.44).pow(.52)) else .0
        gleam.pose(camera+V(.0,.0,-.038),face,if(call)3.25+.84*sin(5*t) else if(studio.waiting)3.53+1.78*cos(studio.age*PI*2) else .0)
        flash.pose(camera+V(.0,.017,-.043),face,bloom*11)
        val sent=(t-studio.sentAt)/1.89
        val fly=sent in .0..1.0 && !studio.posing && !m.active
        val from=if(studio.lastSlot>=0)SnowMail.shelf(studio.lastSlot) else SnowMail.emblem
        val target=camera+V(.0,.025,-.01)
        val pos=from.mix(target,smooth(sent))+V(.049*sin(6*sent),.145*sin(PI*sent),-.143*sin(PI*sent))
        // The same sparkle that flew into the lens now leads the eye
        // up to the empty spot. No camera turn, full-screen flash or zoom.
        if(studio.waiting && studio.age<1.09){
            val u=studio.age/1.09
            val up=target.mix(V(-.015,.331,.548),smooth(u))+V(-.027*sin(PI*u),.0,-.097*sin(PI*u))
            flutter.pose(up,face*spin(z=.62*sin(5*u)),1.41*pulse(u,1.0))
        }else flutter.pose(pos,face*spin(z=.42*sin(7*sent)),1.57*pulse(sent,1.0),fly)
        for(i in burst.indices){
            val a=2*PI*i/burst.size
            val u=((click-i*.014)/1.25).unit()
            val offset=V(.254*cos(a),.077+.089*sin(a),-.042)*smooth(u)
            burst[i].pose(V(.0,.256,.513)+offset,face*spin(z=3*u+a),.87*sin(PI*u))
        }
    }
    // A quick knock calls the robin. It points, it never marks a letter read.
    private fun scout(){
        val d=m.guideAge
        for(i in 0..1){
            val tap=if(m.guideFrom==i)pulse(d,.88) else .0
            val shimmer=.39*(1+sin(t*3.1+i*PI))
            glow[i].pose(SnowMail.lamps[i]+V(.0,.0,-.023),face,2.54+shimmer+3.18*tap)
        }
        if(!m.guiding){
            guide.shown=false;perch.shown=false
            for(piece in wings)piece.shown=false
            for(piece in crumbs)piece.shown=false
            return
        }
        val button=m.guideFrom
        val end=if(m.guideTo<0)Photograph.camera+V(.0,.026,-.029) else SnowMail.shelf(m.guideTo)
        val start=SnowMail.lamps[button]
        val side=if(button==1)-1 else 1
        val landing=smooth((d-.058)/1.12)
        val go=smooth((d-2.95)/.87)
        val alpha=pop(d/.331)*(1-go)
        val above=V(.0,if(m.guideTo<0).038 else .032,-.073)
        val rest=end+above+V(-end.x*.108,-end.y*.097,.0)
        fun path(dt:Double):V{
            val u=smooth((dt-.058)/1.12)
            val v=smooth((dt-2.95)/.87)
            val a=sin(PI*u)
            return start.mix(rest,u)+V(-.125*side*a,.102*a+.004*sin(11*dt),-.092*a)+V(side*.127,.198,.022)*v
        }
        val on=landing*(1-go)
        val nod=on*(.5+.5*sin(9.44*d))
        val tilt=spin(.126+.491*nod,side*(.859-.62*on),.22*sin(d*4.75))
        guide.pose(path(d),face*tilt,.94*alpha)
        for(i in 0..1){
            val j=i*2-1
            val flutter=.465+.867*sin(d*25.3)
            wings[i].pose(V(.016*j,.008,-.01),spin(y=if(j>0).0 else PI,z=flutter*(1-on)-.528*on))
        }
        perch.pose(end+V(-end.x*.092,-end.y*.092,-.055),face,(2.35+nod*1.128)*on)
        for(j in crumbs.indices){
            val k=d-(j+1)*.081
            val spot=path(k)+V(.014*sin(8*k+j),-.018-.026*on,.0)
            crumbs[j].pose(spot,face*spin(z=j+3*t),(.21+.216*cos(4*k+j))*alpha,k>.0)
        }
    }
    fun paint(){drawers();workbench();scout()}
}
