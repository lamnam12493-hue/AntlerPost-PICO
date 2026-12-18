package art.yuletide.antlerpost.play

import kotlin.math.*

/** The last eight lights take the exact route the player composed. Space
 * changes only once, where all of them meet the box above the sleigh. */
internal class Homecoming(private val p:Post) {
    companion object {
        val high=V(.0,.222,-1.037)
        const val TOUCH=1.729
        const val WAIT=1.94
        const val SONG=.844
    }
    private fun sky(id:String,model:String)=p.item("vaultGift"+id,model)
    private fun box(id:String,model:String,parent:String="reply")=p.item("return"+id,model,parent)
    private val sparks=List(8){sky("Star$it","light$it")}
    private val embers=List(8){sky("Torch$it","auraOrb0")}
    private val flecks=List(16){sky("Dust$it",if(it%2==0)"glintAmber" else "spark")}
    private val gathering=sky("Star","litSeed")
    private val sun=sky("Sun","auraOrb0")
    private val gold=box("Halo","auraOrb0")
    private val arc=box("Dawn","auraOrb0")
    private val stamp=box("Emblem","returnSeal")
    private val point=box("Wick","auraOrb0","replyLid")
    private val kiss=box("Shimmer","glintAmber","replyLid")
    private val rays=List(13){box("Ray$it","goldRay")}
    private val burst=List(15){box("Snow$it",when(it%4){1->"glintAmber";3->"snowPetal";2->"spark";else->"starlit"})}
    private val rim=List(6){box("Edge$it","auraOrb0")}
    private val lamps=List(8){box("Bulb$it","auraOrb0","tree")}
    private val candle=box("Crown","auraOrb0","topper")
    private val ribbon=box("FirstStar","starlit","topper")
    private var gathered=true
    private var wrapped=true
    val squeeze get()=pulse(p.age-TOUCH+.056,.227)-.271*pulse(p.age-TOUCH-.171,.16)
    private fun path(i:Int,u:Double):V{
        val f=smooth(u)
        val a=PI*.25*i
        val origin=Town.homes[i]-p.ride.origin+spin(y=Valley.turns[i])*V(Valley.offsets[i],.187,.143)*Town.size(i)
        val side=if(origin.x<.0)-1.0 else 1.0
        val part=sin(PI*f)
        // Pass through each roof before the near star, bending into a spiral
        // with a common endpoint. Never travel between the eyes.
        val x=side*(.136+.085*sin(3.25*f+a))
        val d=origin.mix(high*(1/Town.WORLD),f)
        return d+V(x,.257+.095*cos(a+2.62*f),.071*sin(2*PI*f))*part
    }
    private fun gather(){
        if(p.phase!=Phase.THANKS||p.age>1.397){
            if(gathered){
                for(n in sparks)n.shown=false
                for(n in embers)n.shown=false
                for(n in flecks)n.shown=false
                gathering.shown=false;sun.shown=false;gathered=false
            }
            return
        }
        val t=p.age
        gathered=true
        for(i in 0..7){
            val dt=.047*p.order.indexOf(i)
            val u=(t-dt)/(.777-.014*i)
            val active=u in .0..1.0
            if(active){
                val f=smooth(u)
                val position=path(i,u)
                val s=pop(u/.21)*(1-smooth((u-.856)/.143))
                val shrink=1.411-.966*f
                sparks[i].pose(position,identity,shrink*s)
                embers[i].pose(position,identity,(5.633-3.798*f)*s)
            }else{
                sparks[i].shown=false;embers[i].shown=false
            }
            for(j in 0..1){
                val v=u-.061*(j+1)
                val n=flecks[i*2+j]
                if(v !in .0..1.0){n.shown=false;continue}
                n.pose(path(i,v),spin(z=i+.91*v),(.817-.481*v)*pulse(v,1.0))
            }
        }
        val power=pop((t-.647)/.354)*(1-smooth((t-1.021)/.293))
        val hub=high*(1/Town.WORLD)
        gathering.pose(hub,spin(z=-.326+t*.576),power*.683)
        sun.pose(hub,identity,6.153*power)
    }
    fun decorate(slot:Int,i:Int,at:V):Double{
        val dt=when(p.phase){
            Phase.OPEN->p.age
            Phase.TREE->p.age+SONG
            else->-1.0
        }-.188-slot*.061
        val e=pulse(dt,.426)
        lamps[i].pose(at+V(.0,.0,.0128),identity,4.179*e)
        return pop(dt/.211)
    }
    fun paint(yaw:Double,grip:Double){
        gather()
        val fly=p.phase==Phase.THANKS
        val hold=p.phase==Phase.GIFT
        val open=p.phase==Phase.OPEN
        val tree=p.phase==Phase.TREE
        if(!fly&&!hold&&!open&&!tree){
            if(wrapped){
                for(n in rays)n.shown=false
                for(n in burst)n.shown=false
                for(n in rim)n.shown=false
                gold.shown=false;arc.shown=false;point.shown=false;kiss.shown=false
                candle.shown=false;ribbon.shown=false;stamp.shown=false
                wrapped=false
            }
            return
        }
        wrapped=true
        val t=p.time
        val a=p.age
        val touch=when{
            fly->a-TOUCH
            hold->a+WAIT-TOUCH
            else->-1.0
        }
        val reveal=when{
            open->a
            tree->a+SONG
            else->-1.0
        }
        val incoming=if(fly)1-smooth((a-1.593)/.303) else .0
        val warm=if(fly||hold)1.0 else 1-smooth(reveal/.953)
        val star=pulse(reveal-.404,.913)
        val opening=pulse(reveal,.629)
        val pop=pulse(touch+.052,.454)
        val breath=(1+sin(4.721*t))*.5
        val face=spin(y=-yaw)
        val centre=V(.0,.013,.0)
        val amount=.32*warm+.662*incoming+.39*grip+.947*opening+.541*pop
        gold.pose(centre+face*V(.0,.006,-.038),face,(13.6+.938*breath)*amount)
        arc.pose(centre+face*V(.0,.016+.06*opening,.003),face,10.137*amount)
        stamp.pose(V(.0,-.009,.0443),identity,.831)
        // The central knot remains the one source of light at rest. Grabbing
        // the lid lifts it and the visible light moves with the fingers.
        val gleam=pulse((t+.431)%2.824,.758)
        val bow=V(.0,.017,.018)
        point.pose(bow,identity,((1.31+.895*breath)*warm+2.191*grip+2.337*incoming+2.915*opening))
        kiss.pose(bow+V(.0055,.0042,.002),spin(z=t*1.47),(.171+.496*gleam+.194*pop+.355*grip)*warm)
        if(tree&&a>1.48){
            if(wrapped){
                for(n in rays)n.shown=false
                for(n in burst)n.shown=false
                for(n in rim)n.shown=false
                candle.shown=false;ribbon.shown=false
            }
            return
        }
        val flash=pop+.582*incoming+.765*opening+.246*grip
        for(i in rays.indices){
            val angle=2*PI*i/rays.size+.131*sin(t*1.2)+.381*opening
            val length=(if(i%3==0)4.736 else 2.534)*flash*(.889+.187*sin(t*5+i))
            val r=.059+.015*pop+.03*opening
            val q=face*spin(z=angle)
            val height=cos(angle)
            // Do not send spikes over the deer's eyes.
            val ok=length>.048 && (height>-.74||fly&&a<1.641)
            rays[i].pose3(centre+face*V(.0,.071*opening,-.042)+q*V(.0,r,.0),q,
                V((1.18+.29*flash),max(.001,length),1.0),ok)
        }
        for(j in rim.indices){
            val angle=PI*2*(j+.497)/rim.size+t*.75
            val v=V(.046*sin(angle),.044*cos(angle)+.009*opening,-.022)
            rim[j].pose(centre+face*v,face,(3.5+.679*sin(t*5+j))*(.16*warm+.879*incoming+.683*pop+.867*opening+.396*grip))
        }
        for(j in burst.indices){
            val a0=2.39*j+.427*t
            val move=when{
                open||tree->(reveal-.022*j)/.91
                touch>-.046->(touch+.046-.011*j)/.647
                else->(a-1.022-.014*j)/.524
            }
            val rise=move.unit()
            val dim=pulse(rise,1.0)
            val radius=when{
                open||tree->.029+.122*rise
                touch>-.046->.047+.096*rise
                else->.056+.036*rise
            }
            val y=when{
                open||tree->.032+(.291+.022*(j%4))*rise-.159*rise*rise
                touch>-.046->.004+.044*sin(PI*rise)+.038*rise
                else->.035+.129*rise
            }
            val v=V(sin(a0)*radius,y+.053*cos(a0)*(.493+.472*rise),cos(a0)*.047)
            val size=when(j%4){0->.884;2->.316;1->.624;else->.58}
            burst[j].pose(face*v,face*spin(z=3.961*t+j),size*dim,move in .0..1.0)
        }
        candle.pose(V(.0,.0,.012),identity,8.65*star)
        ribbon.pose(V(.002,.005,.012),spin(z=3.27*t),2.141*star)
    }
}
