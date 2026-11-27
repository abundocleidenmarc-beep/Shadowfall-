package com.abundomarc.shadowfall

import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        setContentView(GameView(this))
    }
}

private class GameView(context: android.content.Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var px = 0.22f
    private var py = 0.73f
    private var hp = 100
    private var gold = 0
    private var enemyHp = 60
    private var attackFlash = 0
    private var movePointer = false
    private var attackPointer = false
    private var joyX = 0f
    private var joyY = 0f
    private var lastTime = System.nanoTime()
    private val stars = (0..70).map { Pair(((it * 137) % 997) / 997f, ((it * 71) % 431) / 431f) }

    private fun color(c: Int) { p.color = c; p.style = Paint.Style.FILL }
    private fun rect(c: Canvas, x: Float, y: Float, w: Float, h: Float, col: Int) { color(col); c.drawRect(x,y,x+w,y+h,p) }
    private fun text(c: Canvas, s: String, x: Float, y: Float, size: Float, col: Int, bold: Boolean = false) {
        color(col); p.textSize=size; p.typeface=if(bold) Typeface.create("serif",Typeface.BOLD) else Typeface.create("sans-serif",Typeface.NORMAL); c.drawText(s,x,y,p)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w=width.toFloat(); val h=height.toFloat()
        val dt=((System.nanoTime()-lastTime)/1e9f).coerceIn(0f,.05f); lastTime=System.nanoTime()
        if(movePointer) { px=(px+joyX*dt*.38f).coerceIn(.08f,.88f); py=(py+joyY*dt*.25f).coerceIn(.48f,.78f) }
        if(attackFlash>0) attackFlash--
        // dusk sky
        canvas.drawColor(Color.rgb(9,12,25))
        val moon=Paint(Paint.ANTI_ALIAS_FLAG); moon.color=Color.rgb(173,184,194); canvas.drawCircle(w*.78f,h*.19f,h*.075f,moon)
        stars.forEach { (sx,sy)-> color(canvasColor(90,118,146)); canvas.drawCircle(sx*w,sy*h,1.4f,p) }
        // distant ruined skyline
        rect(canvas,0f,h*.48f,w,h*.52f,Color.rgb(20,22,35))
        for(i in 0..8) {
            val bx=i*w/8f
            rect(canvas,bx,h*(.31f+(i%3)*.045f),w*.075f,h*.26f,Color.rgb(16,18,29))
            rect(canvas,bx+w*.018f,h*(.27f+(i%3)*.045f),w*.04f,h*.07f,Color.rgb(16,18,29))
        }
        // stone floor
        rect(canvas,0f,h*.79f,w,h*.21f,Color.rgb(45,42,51))
        for(i in 0..18) rect(canvas,i*w/18f,h*.80f,w/18f-2,h*.012f,Color.rgb(68,61,68))
        for(i in 0..5) rect(canvas,i*w/5f,h*(.84f+(i%2)*.06f),w*.17f,h*.004f,Color.rgb(26,25,34))
        // torches
        for(tx in listOf(w*.12f,w*.88f)) {
            rect(canvas,tx,h*.49f,5f,h*.16f,Color.rgb(89,64,53))
            color(Color.rgb(255,143,55)); canvas.drawCircle(tx+2,h*.47f,7f,p)
            color(Color.argb(35,255,120,35)); canvas.drawCircle(tx+2,h*.47f,28f,p)
        }
        // enemy
        val ex=w*.68f; val ey=h*.70f
        rect(canvas,ex-17,ey-30,34f,34f,Color.rgb(83,103,91))
        rect(canvas,ex-13,ey-43,26f,18f,Color.rgb(103,124,104))
        rect(canvas,ex-10,ey-36,5f,4f,Color.rgb(255,70,65)); rect(canvas,ex+5,ey-36,5f,4f,Color.rgb(255,70,65))
        rect(canvas,ex-13,ey+4,9f,15f,Color.rgb(48,54,52)); rect(canvas,ex+5,ey+4,9f,15f,Color.rgb(48,54,52))
        rect(canvas,ex-22,ey-59,44f,5f,Color.DKGRAY); rect(canvas,ex-22,ey-59,44f*enemyHp/60f,5f,Color.rgb(184,49,55))
        // hero shadow and armor
        val hx=w*px; val hy=h*py
        color(Color.argb(80,0,0,0)); canvas.drawOval(hx-24,hy+15,hx+24,hy+24,p)
        rect(canvas,hx-12,hy-34,24f,40f,Color.rgb(57,66,82))
        rect(canvas,hx-15,hy-46,30f,18f,Color.rgb(88,99,116))
        rect(canvas,hx-10,hy-42,20f,8f,Color.rgb(25,31,43))
        rect(canvas,hx-13,hy+5,9f,19f,Color.rgb(38,43,57)); rect(canvas,hx+4,hy+5,9f,19f,Color.rgb(38,43,57))
        rect(canvas,hx+10,hy-24,5f,34f,Color.rgb(170,177,185))
        rect(canvas,hx+7,hy-28,11f,5f,Color.rgb(203,170,112))
        if(attackFlash>0) { color(Color.argb(180,225,230,240)); p.strokeWidth=6f; p.style=Paint.Style.STROKE; canvas.drawArc(hx+4,hy-58,hx+90,hy+24,210f,120f,false,p); p.style=Paint.Style.FILL }
        // HUD
        rect(canvas,18f,16f,170f,15f,Color.rgb(52,27,37)); rect(canvas,18f,16f,170f*hp/100f,15f,Color.rgb(180,48,58))
        text(canvas,"HP $hp/100",22f,49f,16f,Color.WHITE,true)
        text(canvas,"LV 1     GOLD $gold",w-205,31f,17f,Color.rgb(226,207,163),true)
        text(canvas,"THE FORSAKEN CRYPT",w*.38f,35f,18f,Color.rgb(198,184,174),true)
        // touch controls
        color(Color.argb(65,210,220,235)); canvas.drawCircle(w*.12f,h*.83f,48f,p); canvas.drawCircle(w*.12f,h*.83f,20f,p)
        color(Color.argb(110,150,165,190)); canvas.drawCircle(w*.12f+joyX*22,h*.83f+joyY*22,16f,p)
        color(Color.argb(95,180,65,65)); canvas.drawCircle(w*.88f,h*.83f,43f,p); text(canvas,"ATTACK",w*.88f-29,h*.84f+6,13f,Color.WHITE,true)
        color(Color.argb(75,90,130,180)); canvas.drawCircle(w*.77f,h*.88f,27f,p); text(canvas,"DODGE",w*.77f-23,h*.88f+5,10f,Color.WHITE,true)
        invalidate()
    }
    private fun canvasColor(a:Int,r:Int,g:Int)=Color.argb(a.coerceIn(0,255),r.coerceIn(0,255),g.coerceIn(0,255),210)
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val w=width.toFloat(); val h=height.toFloat()
        when(e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_MOVE -> {
                for(i in 0 until e.pointerCount) {
                    val x=e.getX(i); val y=e.getY(i)
                    if(x<w*.30f && y>h*.60f) { movePointer=true; joyX=((x-w*.12f)/55f).coerceIn(-1f,1f); joyY=((y-h*.83f)/55f).coerceIn(-1f,1f) }
                    if(x>w*.82f && y>h*.65f) { if(!attackPointer) { attackPointer=true; attackFlash=12; if(abs(px-.68f)<.25f) { enemyHp-=20; if(enemyHp<=0){enemyHp=60;gold+=10} } } }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> { movePointer=false; attackPointer=false; joyX=0f; joyY=0f }
        }
        return true
    }
}
