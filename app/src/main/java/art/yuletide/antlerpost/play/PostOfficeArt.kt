package art.yuletide.antlerpost.play

import kotlin.math.*

/** The cabinet is attached to the moving sled, never to the player's gaze. */
internal class PostOfficeArt(private val post:Post,private val mail:SnowMail) {
    private fun toy(name:String,shape:String,parent:String="")=
        post.item("ledger$name",shape,if(parent.isEmpty())"" else "ledger$parent")
    private val hands=DeskTricks(post,mail)
    private val garland=GarlandArt(post,mail)
    private val reverse=spin(y=PI)
    private val stars=List(2){toy("Flap$it",if(it==0)"glintMint" else "glintAmber")}
    private val glow=List(2){toy("Wake$it",if(it==0)"auraOrb3" else "auraOrb0")}
    private val pulse=List(8){toy("Seal$it",if(it%4<2)"auraOnset1" else "auraOnset0")}
    private val melody=List(8){toy("Tune$it",if(it%4<2)"trill1" else "trill0")}
    private val trails=List(16){toy("Path$it","auraThread"+(it/2))}
    private val bunny=toy("Sugar","hareHead")
    private val ears=List(2){toy("Candy$it","hareEar","Sugar")}
    private val sweets=List(5){toy("Heart$it",if(it%2==0)"glintPink" else "clump")}
    private val parcels=List(3){toy("Weight$it","focus")}
    private val pen=toy("Ink","glintMint")
    private val letter=toy("Post","replyNote1")
    private val cover=toy("Cover","auraOrb0","Post")
    private val notes=List(20){toy("Note$it",when(it%5){0->"glintPink";2->"glintMint";else->"spark"})}
    private val arcs=List(notes.size){toy("Beam$it",if(it%2==0)"auraOrb0" else "auraOrb3")}
    private val fireworks=List(6){toy("Air$it",if(it%2==0)"glintAmber" else "glintRose")}
    private val horizon=List(2){toy("Glow$it","auraOrb0")}
    private val fresh get()=post.time-mail.openedAt
    private val t get()=post.time
    private fun behind(){
        for(j in 0..1){
            val swell=pulse(mail.sideAge(j),.702)
            val cue=if(mail.focusSide==j).67+.28*cos(5.2*t) else .0
            val s=j*2.0-1
            val at=if(mail.active)V(-s*.29,.041+.012*sin(t*2.6),.526)
                else V(-s*.066,.181+.008*sin(4*t),.529)
            val scale=.92+.12*sin(3*t)+swell*.78+cue*.492
            stars[j].pose(at,reverse*spin(z=-.38*t*s),scale)
            glow[j].pose(at,reverse,2.7*scale)
            val front=V(.221*s,-.281,-.516)*(1.0/Town.WORLD)
            horizon[j].pose(front,identity,if(mail.front && mail.active)(.42+1.84*max(swell,cue))else .0)
        }
        val jump=max(.0,sin(t*2.56)).pow(3.0)
        letter.pose(V(.115,-.103+.029*jump,.513),spin(-1.15+.742*jump,PI,.041+.2*jump),.485,!mail.active && !post.inConcert)
        cover.pose(V(.0,.0,.015),identity,1.414+2.08*jump)
        for(i in 0..7){
            val u=mail.since(i)
            val live=mail.popAt(i)
            val spot=SnowMail.shelf(i)+V(.0,.018*live,-.076*live)
            pulse[i].pose(spot,reverse*spin(z=t*1.66),(.071+.016*live)*live,live>.12)
            val fly=u/.77
            val on=fly in .0..1.2
            if(!on && fly>1.32) {
                melody[i].shown=false;trails[i*2].shown=false;trails[i*2+1].shown=false;continue
            }
            val end=V((i%4-1.5)*.064,if(mail.garland.awarded).19 else .239,.485)
            val side=if(i%4<2)1.0 else -1.0
            fun climb(f:Double)=SnowMail.shelf(i).mix(end,smooth(f))+
                V(.073*side*sin(PI*f),(if(mail.garland.awarded).038 else .083)*sin(PI*f),-.136*sin(PI*f)-.036)
            melody[i].pose(climb(fly),reverse*spin(z=.53*sin(6.28*fly)),1.23*pulse(fly,1.2),on)
            for(j in 0..1){
                val f=fly-.069*(j+1)
                trails[i*2+j].pose(climb(f),reverse,.87*pulse(f,1.16),f in .0..1.16)
            }
        }
    }
    private fun props(){
        val age=mail.sinceProp(0)
        val bounce=pop(age/.47)*(1-smooth((age-2.46)/.61))
        val mug=SnowMail.cup+V(.0,.005+.035*bounce+.005*cos(age*6),-.009)
        bunny.pose(mug,spin(.136*sin(t*6.1),PI+.27*sin(t*3.9),.105*cos(t*5.77)),.818*bounce)
        for(i in 0..1){
            val s=i*2-1
            ears[i].pose(V(s*.018,.029,-.006),spin(-.29,.0,-s*(.236+.24*sin(6.27*t))))
        }
        for(i in sweets.indices){
            val a=(age-.175*i)/1.83
            val v=SnowMail.cup+V(-.029*sin(5*a+i*1.73),.04+.221*a,-.047-.033*sin(PI*a))
            sweets[i].pose(v,reverse*spin(z=1.27*sin(4*a+i)),(if(i%2==0).89 else .27)*pulse(a,1.0),a in .0..1.0)
        }
        for(i in parcels.indices){
            val u=(mail.sinceProp(1)-.17*i)/1.98
            val a=sin(PI*u.unit())
            val v=SnowMail.weight+V((i-1)*.037*a,.023+(.105+.091*(1-abs(i-1)))*a,-.029-.031*a)
            parcels[i].pose(v,reverse*spin(z=6.28*u+i*.21),2.116*pulse(u,1.0),u in .0..1.0)
        }
        val dt=mail.sinceProp(2)
        val move=pulse(dt,1.738)
        val curve=V(.02-.065*move*cos(4*dt),.031+.079*move+.031*move*sin(8*dt),-.043)
        pen.pose(SnowMail.pen+curve,reverse*spin(z=t*3.7),.911*move)
    }

    private var painted=true
    private fun constellation(){
        val reveal=mail.heart
        if(!mail.active || reveal<=0){
            if(painted){
                for(n in notes)n.shown=false
                for(n in arcs)n.shown=false
                for(n in fireworks)n.shown=false
                painted=false
            }
            return
        }
        painted=true
        val right=mail.front
        val d=if(right)2.77 else 1.0
        val centre=if(right)V(.278,.283,-1.37) else V(-.112,.294,.489)
        val face=if(right)identity else reverse
        val r=(.073+.0031*sin(4.11*t)+.012*pulse(t-mail.last,.34))*d
        val twirl=spin(.134*sin(1.48*t),.19*cos(1.07*t),.053*sin(1.88*t))
        fun at(i:Int):V{
            val a=PI*2*i/notes.size
            val v=if(mail.matched){
                val x=sin(a)
                V(x*x*x,(13*cos(a)-5*cos(2*a)-2*cos(3*a)-cos(4*a))/16.0,.097*sin(a*2+t))
            }else{
                val f=if(i%4==0)1.074 else if(i%4==2).503 else .698
                V(f*sin(a),f*cos(a),.127*cos(a*5+t))
            }
            return centre+face*(twirl*v)*(r*reveal)
        }
        var start=at(0)
        for(i in notes.indices){
            val end=at(i+1)
            val alpha=pop((reveal*1.45-.72*i/notes.size)/.54)
            val wave=.79+.28*cos(4.97*t+.83*i)
            notes[i].pose(start,face*spin(z=t*.66+i),d*alpha*wave*(if(i%4==0).843 else .534))
            val size=V((end-start).length()*82.0,.671*d,.56*d)*alpha
            arcs[i].pose3((start+end)*.5,alongX(end-start),size,alpha>.001)
            start=end
        }
        for(i in fireworks.indices){
            val u=(fresh*.62+.16667*i)%1.0
            val a=i*2.383+t*.27
            val pos=centre+face*V(sin(a),cos(a),.236)*(r*(.79+.84*u))
            fireworks[i].pose(pos,face*spin(z=t+a),.482*d*reveal*sin(PI*u))
        }
    }
    fun paint(){hands.paint();behind();props();constellation();garland.paint()}
}
