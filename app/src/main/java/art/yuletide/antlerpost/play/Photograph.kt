package art.yuletide.antlerpost.play

/** Eight houses are organising a surprise for their photographer.
 * Keep the invitation and the exposure apart from visits, stamps and songs. */
internal class Photograph(private val game:Post){
    companion object {
        const val LETTERS=255
        const val INVITED=256
        const val PRINTED=512
        const val LIMIT=LETTERS+INVITED+PRINTED
        const val CLICK=3.16
        const val WRAP=6.06
        val camera=V(-.116,-.093,.514)
        val homes=listOf("姜饼烤坊","雪兔邮局","圣诞玩具坊","企鹅冰鞋铺","小熊糖果铺","狐狸制琴坊","猫头鹰观星台","猫咪星灯铺")
        val slips=listOf(
            "姜饼数了三遍。咦，给拍照的人也留一块呀！",
            "他替全镇送过信。今天，寄一封给他吧。",
            "把快门拧上发条，数到三再拍。够他跑过来啦！",
            "台阶上的冰扫干净啦。他总跑得那么急。",
            "这颗薄荷糖，藏进他那顶绿帽子的夹层里。",
            "我拉长最后一个音。嘘，等他站好。",
            "镜头往右挪一点。看，中间还站得下一个人。",
            "灯再举高一点。邮差要回家啦。")
        val after=listOf(
            "绿帽子上多了一点姜饼屑。别告诉他。",
            "他把这封信折好，放进最靠近心口的衣袋。",
            "咔嚓！发条小马替我们踩了快门。",
            "我悄悄扶了他一下。你看得出来吗？",
            "他的帽子一歪，薄荷糖就掉进了我手里。",
            "他一笑，我就拉错了一个音。再听一回？",
            "今晚数星星，得把照片里亮亮的眼睛也算上。",
            "打烊啦。只留一盏灯，等他把照片取走。")
    }
    var journal=0; private set
    val opened get()=journal and LETTERS
    val invited get()=opened==LETTERS || journal and INVITED!=0
    val printed get()=journal and PRINTED!=0
    var lastSlot=-1;private set
    var lastRead=-1000.0;private set
    var sentAt=-1000.0;private set
    var packageAt=-1000.0;private set
    var lastBox=-1;private set
    var started=-1000.0;private set
    private var clicked=false
    var withPostman=false;private set
    val age get()=game.time-started
    val posing get()=age>=.0 && age<WRAP && !game.inConcert
    val waiting get()=posing && age<CLICK
    val picture get()=when{
        printed -> 7
        game.bestFriends -> 6
        game.hasPicture -> 5
        else -> 0
    }
    val nextSlip get()=if(invited)-1 else (0..7).firstOrNull { !read(it) }?:-1
    val cue get()=when{
        waiting && age<1.04 -> if(withPostman)"三！邮差，快跑！" else "三！大家往中间挤一挤。"
        waiting && age<2.08 -> "二！小企鹅，别滑走！"
        waiting -> "一！看这里——"
        posing && withPostman -> "咔嚓！这回，寄信的人也在照片里。"
        posing && game.bestFriends -> "咔嚓！邮差在镜头后面笑呢。"
        posing -> "咔嚓！邮差在镜头后面。也叫上他吧！"
        else -> ""
    }
    fun restore(value:Int){
        journal=if(value in 0..LIMIT)value else 0
        if(!invited)journal=journal and PRINTED.inv()
    }
    fun clear(){
        started=-1000.0;lastRead=-1000.0;lastSlot=-1;sentAt=-1000.0
        packageAt=-1000.0;lastBox=-1;clicked=false;withPostman=false
    }
    fun invite(){
        if(!invited)sentAt=game.time
        journal=journal or INVITED
    }
    fun read(i:Int)=i in 0..7 && opened and (1 shl i)!=0
    fun open(i:Int,box:Boolean=false):String{
        val before=invited
        if(box){lastBox=i;packageAt=game.time}
        lastSlot=i;lastRead=game.time
        journal=journal or (1 shl i)
        if(!before && invited){
            sentAt=game.time
            game.sound("starwake",camera*Town.WORLD,.44,1.149)
        }
        return if(printed)after[i] else slips[i]
    }
    fun take(){
        if(waiting)return
        started=game.time;clicked=false;withPostman=invited
        game.sound("tight",camera*Town.WORLD,.46,.897)
    }
    fun tick(){
        if(started<0||clicked)return
        if(age>=CLICK){
            clicked=true
            if(withPostman)journal=journal or PRINTED
            game.sound("snapphoto",camera*Town.WORLD,.57,1.0)
            game.sound("glass",SnowMail.emblem*Town.WORLD,.334,1.51)
        }
    }
}
