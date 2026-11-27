package com.abundomarc.shadowfall

import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import android.content.Context
import kotlin.math.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        setContentView(GameView(this))
    }
}

private class GameView(context: Context) : View(context) {
    private val prefs = context.getSharedPreferences("shadowfall_save", Context.MODE_PRIVATE)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var scene = 0
    private var className = "WARRIOR"
    private var px = .20f
    private var py = .72f
    private var hp = 100
    private var maxHp = 100
    private var gold = prefs.getInt("gold", 0)
    private var level = prefs.getInt("level", 1)
    private var xp = prefs.getInt("xp", 0)
    private var kills = prefs.getInt("kills", 0)
    private var zone = prefs.getInt("zone", 1).coerceIn(1,5)
    private var enemyHp = 55
    private var enemyMax = 55
    private var enemyX = .70f
    private var enemyAttack = 0f
    private var attackCooldown = 0f
    private var attackFlash = 0f
    private var hurtFlash = 0f
    private var potionCount = prefs.getInt("potions", 3)
    private var movePointer = false
    private var attackPointer = false
    private var joyX = 0f
    private var joyY = 0f
    private var lastTime = System.nanoTime()
    private val stars = (0..80).map { Pair(((it * 137) % 997) / 997f, ((it * 71) % 431) / 431f) }
    private val zoneNames = listOf("THE FORSAKEN CRYPT","ASHEN WOODLAND","FROSTBITE PASS","DROWNED CITADEL","THE ABYSSAL THRONE")

    private fun color(c:Int) { p.color=c; p.style=Paint.Style.FILL }
    private fun rect(c:Canvas,x:Float,y:Float,w:Float,h:Float,col:Int) { color(col); c.drawRect(x,y,x+w,y+h,p) }
    private fun txt(c:Canvas,s:String,x:Float,y:Float,size:Float,col:Int,bold:Boolean=false) {
        color(col); p.textSize=size; p.typeface=if(bold) Typeface.create("serif",Typeface.BOLD) else Typeface.create("sans-serif",Typeface.NORMAL); c.drawText(s,x,y,p)
    }
    private fun save() { prefs.edit().putInt("gold",gold).putInt("level",level).putInt("xp",xp).putInt("kills",kills).putInt("zone",zone).putInt("potions",potionCount).apply() }
    private fun xpNeed() = 60 + level*35
    private fun startGame() { scene=1; hp=maxHp; enemyHp=enemyMax; lastTime=System.nanoTime() }
    private fun spawnEnemy() { enemyMax=55+zone*22+level*5; enemyHp=enemyMax; enemyX=(.61f + (kills%3)*.08f).coerceAtMost(.82f); enemyAttack=0f }
    private fun hitEnemy() {
        if(attackCooldown>0f) return
        attackCooldown=.42f; attackFlash=.20f
        if(abs(px-enemyX)<.31f) {
            val damage=when(className) { "ASSASSIN"->30+level*3; "MAGE"->24+level*3; "RANGER"->22+level*3; else->25+level*4 }
            enemyHp-=damage
            if(enemyHp<=0) {
                kills++; gold+=12+zone*5; xp+=25+zone*8
                if(xp>=xpNeed()) { xp-=xpNeed(); level++; maxHp+=12; hp=maxHp }
                if(kills%5==0 && zone<5) { zone++; potionCount++ }
                save(); spawnEnemy()
            }
        }
    }
    private fun usePotion() { if(potionCount>0 && hp<maxHp) { potionCount--; hp=(hp+45).coerceAtMost(maxHp); save() } }
    override fun onDraw(c:Canvas) {
        super.onDraw(c)
        val w=width.toFloat(); val h=height.toFloat()
        val dt=((System.nanoTime()-lastTime)/1e9f).coerceIn(0f,.05f); lastTime=System.nanoTime()
        if(scene==1) {
            if(movePointer) { px=(px+joyX*dt*.42f).coerceIn(.06f,.91f); py=(py+joyY*dt*.26f).coerceIn(.50f,.79f) }
            attackCooldown=(attackCooldown-dt).coerceAtLeast(0f); attackFlash=(attackFlash-dt).coerceAtLeast(0f); hurtFlash=(hurtFlash-dt).coerceAtLeast(0f)
            enemyAttack+=dt
            if(enemyAttack>1.5f && abs(px-enemyX)<.35f) { enemyAttack=0f; hp-=if(zone==5) 13 else 8; hurtFlash=.18f; if(hp<=0) { hp=0; scene=2; save() } }
        }
        c.drawColor(Color.rgb(8,10,20))
        val moon=Paint(Paint.ANTI_ALIAS_FLAG); moon.color=Color.rgb(156,169,185); c.drawCircle(w*.79f,h*.18f,h*.07f,moon)
        stars.forEach { (sx,sy)-> color(Color.rgb(95,115,145)); c.drawCircle(sx*w,sy*h,1.3f,p) }
        rect(c,0f,h*.46f,w,h*.54f,Color.rgb(19,21,33))
        for(i in 0..9) { val bx=i*w/9f; rect(c,bx,h*(.31f+(i%3)*.045f),w*.07f,h*.26f,Color.rgb(14,16,27)); rect(c,bx+w*.015f,h*(.27f+(i%3)*.045f),w*.04f,h*.07f,Color.rgb(14,16,27)) }
        rect(c,0f,h*.79f,w,h*.21f,Color.rgb(43,40,49))
        for(i in 0..20) rect(c,i*w/20f,h*.80f,w/20f-2,h*.012f,Color.rgb(67,60,67))
        for(tx in listOf(w*.12f,w*.88f)) { rect(c,tx,h*.49f,5f,h*.16f,Color.rgb(89,64,53)); color(Color.rgb(255,143,55)); c.drawCircle(tx+2,h*.47f,7f,p); color(Color.argb(28,255,120,35)); c.drawCircle(tx+2,h*.47f,27f,p) }
        if(scene==1) {
            val ex=w*enemyX; val ey=h*.70f
            val monster=when(zone){1->Color.rgb(83,103,91);2->Color.rgb(105,83,65);3->Color.rgb(100,117,145);4->Color.rgb(65,111,119);else->Color.rgb(115,65,83)}
            rect(c,ex-18,ey-30,36f,34f,monster); rect(c,ex-14,ey-45,28f,19f,monster)
            rect(c,ex-10,ey-37,5f,4f,Color.rgb(255,65,65)); rect(c,ex+5,ey-37,5f,4f,Color.rgb(255,65,65))
            rect(c,ex-14,ey+4,10f,16f,Color.rgb(43,45,52)); rect(c,ex+5,ey+4,10f,16f,Color.rgb(43,45,52))
            rect(c,ex-24,ey-59,48f,6f,Color.DKGRAY); rect(c,ex-24,ey-59,48f*enemyHp/enemyMax,6f,Color.rgb(190,48,58))
            val hx=w*px; val hy=h*py
            color(Color.argb(75,0,0,0)); c.drawOval(hx-25,hy+15,hx+25,hy+25,p)
            rect(c,hx-13,hy-34,26f,40f,if(hurtFlash>0) Color.RED else Color.rgb(57,66,82))
            rect(c,hx-16,hy-47,32f,19f,Color.rgb(89,99,116)); rect(c,hx-10,hy-42,20f,8f,Color.rgb(25,31,43))
            rect(c,hx-13,hy+5,9f,19f,Color.rgb(38,43,57)); rect(c,hx+4,hy+5,9f,19f,Color.rgb(38,43,57))
            rect(c,hx+11,hy-24,5f,34f,Color.rgb(175,180,190))
            if(attackFlash>0) { color(Color.argb(190,230,230,240)); p.style=Paint.Style.STROKE; p.strokeWidth=7f; c.drawArc(hx+3,hy-58,hx+94,hy+25,205f,135f,false,p); p.style=Paint.Style.FILL }
            rect(c,18f,15f,180f,15f,Color.rgb(55,27,38)); rect(c,18f,15f,180f*hp/maxHp,15f,Color.rgb(185,48,60))
            txt(c,"HP $hp/$maxHp",22f,49f,16f,Color.WHITE,true)
            txt(c,"LV $level   GOLD $gold",w-205,29f,16f,Color.rgb(231,210,163),true)
            txt(c,zoneNames[zone-1],w*.37f,34f,18f,Color.rgb(200,185,176),true)
            txt(c,"XP $xp/${xpNeed()}   KILLS $kills",22f,69f,13f,Color.LTGRAY)
            color(Color.argb(65,210,220,235)); c.drawCircle(w*.12f,h*.83f,48f,p); c.drawCircle(w*.12f,h*.83f,20f,p)
            color(Color.argb(110,150,165,190)); c.drawCircle(w*.12f+joyX*22,h*.83f+joyY*22,16f,p)
            color(Color.argb(105,180,65,65)); c.drawCircle(w*.88f,h*.83f,43f,p); txt(c,"ATTACK",w*.88f-29,h*.84f+6,13f,Color.WHITE,true)
            color(Color.argb(105,65,105,155)); c.drawCircle(w*.76f,h*.83f,32f,p); txt(c,"POTION",w*.76f-25,h*.83f+5,11f,Color.WHITE,true)
            txt(c,"POTIONS $potionCount",w*.70f,h*.94f,11f,Color.WHITE)
        } else {
            rect(c,w*.18f,h*.17f,w*.64f,h*.65f,Color.rgb(17,20,33))
            txt(c,"SHADOWFALL",w*.34f,h*.31f,34f,Color.rgb(218,199,164),true)
            txt(c,"RISE OF THE FORSAKEN",w*.34f,h*.37f,16f,Color.LTGRAY,true)
            if(scene==0) {
                txt(c,"CHOOSE YOUR CLASS",w*.39f,h*.49f,17f,Color.WHITE,true)
                txt(c,"WARRIOR   ASSASSIN   MAGE   RANGER",w*.27f,h*.57f,16f,Color.rgb(221,194,151),true)
                txt(c,"TAP LEFT / CENTER / RIGHT TO SELECT",w*.29f,h*.64f,12f,Color.LTGRAY)
                txt(c,"TAP BELOW TO BEGIN",w*.38f,h*.74f,14f,Color.WHITE,true)
                txt(c,"SAVED: LV $level  GOLD $gold  KILLS $kills",w*.34f,h*.79f,12f,Color.LTGRAY)
            } else {
                txt(c,"YOU HAVE FALLEN",w*.37f,h*.50f,25f,Color.rgb(206,77,79),true)
                txt(c,"TAP TO RETURN TO THE CRYPT",w*.34f,h*.62f,16f,Color.WHITE,true)
                txt(c,"LEVEL $level   GOLD $gold   KILLS $kills",w*.34f,h*.70f,14f,Color.LTGRAY)
            }
        }
        invalidate()
    }
    override fun onTouchEvent(e:MotionEvent):Boolean {
        val w=width.toFloat(); val h=height.toFloat()
        when(e.actionMasked) {
            MotionEvent.ACTION_DOWN,MotionEvent.ACTION_POINTER_DOWN,MotionEvent.ACTION_MOVE -> {
                for(i in 0 until e.pointerCount) {
                    val x=e.getX(i); val y=e.getY(i)
                    if(scene!=1) {
                        if(scene==0 && y>h*.50f && y<h*.64f) className=when { x<w*.39f->"WARRIOR"; x<w*.57f->"ASSASSIN"; x<w*.74f->"MAGE"; else->"RANGER" }
                        else if(y>h*.64f || scene==2) startGame()
                    } else {
                        if(x<w*.30f && y>h*.60f) { movePointer=true; joyX=((x-w*.12f)/55f).coerceIn(-1f,1f); joyY=((y-h*.83f)/55f).coerceIn(-1f,1f) }
                        if(x>w*.82f && y>h*.65f && !attackPointer) { attackPointer=true; hitEnemy() }
                        if(x>w*.68f && x<w*.82f && y>h*.65f) usePotion()
                    }
                }
            }
            MotionEvent.ACTION_UP,MotionEvent.ACTION_POINTER_UP,MotionEvent.ACTION_CANCEL -> { movePointer=false; attackPointer=false; joyX=0f; joyY=0f }
        }
        return true
    }
}
