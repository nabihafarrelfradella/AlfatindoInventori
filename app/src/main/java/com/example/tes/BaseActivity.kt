package com.example.tes

import android.os.Bundle
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

open class BaseActivity : AppCompatActivity() {

    protected open fun applyAutoSystemBarPadding(): Boolean = true

    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
        if (!applyAutoSystemBarPadding()) return

        val content = findViewById<ViewGroup>(android.R.id.content)
        val root = content?.getChildAt(0) ?: return
        val initLeft = root.paddingLeft
        val initTop = root.paddingTop
        val initRight = root.paddingRight
        val initBottom = root.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                initLeft + bars.left,
                initTop + bars.top,
                initRight + bars.right,
                initBottom + bars.bottom
            )
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }
}
