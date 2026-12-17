package org.fossify.math.helpers

import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration

class KeypadTouchListener(private val clickOnTouchDown: Boolean = true) : View.OnTouchListener {
    private var handlesTouch = false
    private var longPress: Runnable? = null

    override fun onTouch(view: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val canScroll = view.hasScrollableParent()
                if (!canScroll) {
                    view.parent?.requestDisallowInterceptTouchEvent(true)
                }

                handlesTouch = clickOnTouchDown && !canScroll
                if (handlesTouch) {
                    view.drawableHotspotChanged(event.x, event.y)
                    view.isPressed = true
                    view.performClick()
                    scheduleLongPress(view)
                }
            }

            MotionEvent.ACTION_MOVE -> {
                if (handlesTouch) {
                    view.drawableHotspotChanged(event.x, event.y)
                    if (!view.isInside(event)) {
                        release(view)
                    }
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (handlesTouch) {
                    release(view)
                }
            }
        }

        return handlesTouch
    }

    private fun scheduleLongPress(view: View) {
        if (view.isLongClickable) {
            longPress = Runnable { view.performLongClick() }.also {
                view.postDelayed(it, ViewConfiguration.getLongPressTimeout().toLong())
            }
        }
    }

    private fun release(view: View) {
        view.isPressed = false
        longPress?.let { view.removeCallbacks(it) }
        longPress = null
    }

    private fun View.isInside(event: MotionEvent): Boolean {
        val slop = ViewConfiguration.get(context).scaledTouchSlop
        val insideX = event.x >= -slop && event.x < width + slop
        val insideY = event.y >= -slop && event.y < height + slop
        return insideX && insideY
    }

    private fun View.hasScrollableParent(): Boolean {
        var parent = parent
        while (parent is View) {
            if (parent.canScrollVertically(1) || parent.canScrollVertically(-1)) {
                return true
            }
            parent = parent.parent
        }
        return false
    }
}
