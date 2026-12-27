package com.example

import android.app.Activity
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    companion object {
        private const val STATE_SOLVED_KEY = "state_solved_key"
        private const val TIME_PATTERN = "MM-dd HH:mm:ss"
    }

    private lateinit var inputs: Map<ParamKey, EditText>
    private lateinit var tvStatus: TextView
    private lateinit var tvHistoryHeader: TextView
    private lateinit var tvClearHistory: TextView
    private lateinit var tvEmptyHistory: TextView
    private lateinit var llHistoryContainer: LinearLayout
    private lateinit var historyStore: HistoryStore

    private val historyList = mutableListOf<CalcRecord>()
    private var isProgrammaticEdit = false
    private var highlightedKey: ParamKey? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        applyEdgeToEdgeInsets()
        bindViews()
        setupListeners()

        historyStore = HistoryStore(this)
        historyList.clear()
        historyList.addAll(historyStore.load())
        renderHistory()

        val savedKeyName = savedInstanceState?.getString(STATE_SOLVED_KEY)
        if (savedKeyName != null) {
            ParamKey.entries.find { it.name == savedKeyName }?.let { highlightSolvedInput(it) }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        highlightedKey?.let { outState.putString(STATE_SOLVED_KEY, it.name) }
    }

    /**
     * 遵循 android-slim-template 规范：
     * 纯框架 API 23~35+ WindowInsets Edge-to-Edge 安全边距适配，兼容刘海屏、手势条与软键盘。
     */
    private fun applyEdgeToEdgeInsets() {
        val scrollRoot = findViewById<View>(R.id.scrollRoot)
        scrollRoot.setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(
                    WindowInsets.Type.systemBars() or
                        WindowInsets.Type.displayCutout() or
                        WindowInsets.Type.ime()
                )
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            } else {
                @Suppress("DEPRECATION")
                view.setPadding(
                    insets.systemWindowInsetLeft,
                    insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight,
                    insets.systemWindowInsetBottom
                )
            }
            insets
        }
        scrollRoot.requestApplyInsets()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.setSystemBarsAppearance(
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            )
        }
    }

    private fun bindViews() {
        findViewById<TextView>(R.id.tvAppTitle).text = getString(R.string.app_name)
        findViewById<ImageView>(R.id.ivAppIcon).clipToOutline = true

        inputs = linkedMapOf(
            ParamKey.X0 to findViewById(R.id.etX0),
            ParamKey.Y0 to findViewById(R.id.etY0),
            ParamKey.XC to findViewById(R.id.etXc),
            ParamKey.YC to findViewById(R.id.etYc),
            ParamKey.X1 to findViewById(R.id.etX1),
            ParamKey.Y1 to findViewById(R.id.etY1)
        )
        tvStatus = findViewById(R.id.tvStatus)
        tvHistoryHeader = findViewById(R.id.tvHistoryHeader)
        tvClearHistory = findViewById(R.id.tvClearHistory)
        tvEmptyHistory = findViewById(R.id.tvEmptyHistory)
        llHistoryContainer = findViewById(R.id.llHistoryContainer)
    }

    private fun setupListeners() {
        inputs.values.forEach { editText ->
            editText.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    if (!isProgrammaticEdit && highlightedKey != null) {
                        resetInputHighlights()
                    }
                }
            })
        }

        inputs[ParamKey.Y1]?.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                performCalculation()
                true
            } else {
                false
            }
        }

        findViewById<Button>(R.id.btnCalculate).setOnClickListener {
            performCalculation()
        }
        findViewById<Button>(R.id.btnClear).setOnClickListener {
            clearInputs()
        }
        tvClearHistory.setOnClickListener {
            if (historyList.isNotEmpty()) {
                historyList.clear()
                historyStore.save(historyList)
                renderHistory()
                showStatus(getString(R.string.status_history_cleared), StatusTone.NEUTRAL)
            }
        }
    }

    private fun resetInputHighlights() {
        highlightedKey = null
        val textColor = getColor(R.color.text_primary)
        inputs.values.forEach { et ->
            et.setBackgroundResource(R.drawable.bg_input_normal)
            et.setTypeface(null, Typeface.NORMAL)
            et.setTextColor(textColor)
        }
    }

    private fun highlightSolvedInput(key: ParamKey) {
        resetInputHighlights()
        highlightedKey = key
        inputs[key]?.apply {
            setBackgroundResource(R.drawable.bg_input_solved)
            setTypeface(null, Typeface.BOLD)
            setTextColor(getColor(R.color.success_text))
        }
    }

    private fun clearInputs() {
        isProgrammaticEdit = true
        inputs.values.forEach { it.setText("") }
        isProgrammaticEdit = false
        resetInputHighlights()
        showStatus(getString(R.string.status_cleared), StatusTone.NEUTRAL)
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
        currentFocus?.let { imm.hideSoftInputFromWindow(it.windowToken, 0) }
    }

    private fun performCalculation() {
        hideKeyboard()
        val rawInputs = inputs.mapValues { (_, editText) -> editText.text?.toString().orEmpty() }
        when (val outcome = LerpSolver.solve(rawInputs)) {
            is SolveOutcome.Failure -> showStatus(resolveErrorMessage(outcome.error), StatusTone.ERROR)
            is SolveOutcome.Success -> {
                isProgrammaticEdit = true
                inputs[outcome.target]?.setText(outcome.formatted)
                isProgrammaticEdit = false
                highlightSolvedInput(outcome.target)

                showStatus(
                    getString(R.string.status_solve_success, outcome.target.label, outcome.formatted),
                    StatusTone.SUCCESS
                )

                val now = SimpleDateFormat(TIME_PATTERN, Locale.getDefault()).format(Date())
                val record = CalcRecord(
                    timestamp = now,
                    solvedKey = outcome.target.label,
                    x0 = outcome.values.getValue(ParamKey.X0),
                    xc = outcome.values.getValue(ParamKey.XC),
                    x1 = outcome.values.getValue(ParamKey.X1),
                    y0 = outcome.values.getValue(ParamKey.Y0),
                    yc = outcome.values.getValue(ParamKey.YC),
                    y1 = outcome.values.getValue(ParamKey.Y1)
                )
                historyList.add(0, record)
                if (historyList.size > HistoryStore.MAX_HISTORY_COUNT) {
                    historyList.subList(HistoryStore.MAX_HISTORY_COUNT, historyList.size).clear()
                }
                historyStore.save(historyList)
                renderHistory()
            }
        }
    }

    private fun resolveErrorMessage(error: SolveError): String = when (error) {
        is SolveError.InvalidNumber -> getString(R.string.status_invalid_number, error.key.label)
        SolveError.AllFilled -> getString(R.string.status_all_filled)
        is SolveError.NotEnoughParameters -> getString(R.string.status_not_enough, error.filledCount)
        is SolveError.DivisionByZero -> when (error.target) {
            ParamKey.YC -> getString(R.string.err_div_zero_yc)
            ParamKey.XC -> getString(R.string.err_div_zero_xc)
            ParamKey.X1 -> getString(R.string.err_div_zero_x1)
            ParamKey.Y1 -> getString(R.string.err_div_zero_y1)
            ParamKey.X0 -> getString(R.string.err_div_zero_x0)
            ParamKey.Y0 -> getString(R.string.err_div_zero_y0)
        }
        SolveError.InvalidResult -> getString(R.string.err_invalid_result)
    }

    private enum class StatusTone { NEUTRAL, SUCCESS, ERROR }

    private fun showStatus(message: String, tone: StatusTone) {
        tvStatus.text = message
        when (tone) {
            StatusTone.ERROR -> {
                tvStatus.setBackgroundResource(R.drawable.bg_status_error)
                tvStatus.setTextColor(getColor(R.color.error_text))
            }
            StatusTone.SUCCESS -> {
                tvStatus.setBackgroundResource(R.drawable.bg_status_success)
                tvStatus.setTextColor(getColor(R.color.success_text))
            }
            StatusTone.NEUTRAL -> {
                tvStatus.setBackgroundResource(R.drawable.bg_status_neutral)
                tvStatus.setTextColor(getColor(R.color.text_secondary))
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun renderHistory() {
        tvHistoryHeader.text = getString(
            R.string.history_header,
            historyList.size,
            HistoryStore.MAX_HISTORY_COUNT
        )
        tvClearHistory.visibility = if (historyList.isEmpty()) View.GONE else View.VISIBLE
        tvEmptyHistory.visibility = if (historyList.isEmpty()) View.VISIBLE else View.GONE
        llHistoryContainer.removeAllViews()

        val successAccent = getColor(R.color.success_accent)
        val textHint = getColor(R.color.text_hint)
        val textSecondary = getColor(R.color.text_secondary)
        val dangerAction = getColor(R.color.danger_action)

        historyList.forEachIndexed { index, item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_history_item)
                setPadding(dp(12), dp(4), dp(4), dp(12))
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (index > 0) topMargin = dp(8)
                }
                setOnClickListener {
                    applyRecordToInputs(item)
                }
            }

            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val tvBadge = TextView(this).apply {
                text = getString(
                    R.string.history_item_badge,
                    index + 1,
                    item.solvedKey,
                    item.solvedValueString()
                )
                setTextColor(successAccent)
                textSize = 13.5f
                setTypeface(null, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val tvTime = TextView(this).apply {
                text = item.timestamp
                setTextColor(textHint)
                textSize = 11f
                setPadding(0, 0, dp(4), 0)
            }

            val tvDelete = TextView(this).apply {
                text = getString(R.string.action_delete)
                contentDescription = getString(R.string.cd_delete_record, index + 1)
                setTextColor(dangerAction)
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                minWidth = dp(48)
                minHeight = dp(48)
                setPadding(dp(8), 0, dp(8), 0)
                setBackgroundResource(R.drawable.bg_action_text)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    if (index in historyList.indices) {
                        historyList.removeAt(index)
                        historyStore.save(historyList)
                        renderHistory()
                    }
                }
            }

            topRow.addView(tvBadge)
            topRow.addView(tvTime)
            topRow.addView(tvDelete)

            val tvXLine = TextView(this).apply {
                text = getString(
                    R.string.history_item_x,
                    LerpSolver.formatNumber(item.x0),
                    LerpSolver.formatNumber(item.xc),
                    LerpSolver.formatNumber(item.x1)
                )
                setTextColor(textSecondary)
                textSize = 12.5f
                setPadding(0, 0, dp(8), 0)
            }

            val tvYLine = TextView(this).apply {
                text = getString(
                    R.string.history_item_y,
                    LerpSolver.formatNumber(item.y0),
                    LerpSolver.formatNumber(item.yc),
                    LerpSolver.formatNumber(item.y1)
                )
                setTextColor(textSecondary)
                textSize = 12.5f
                setPadding(0, dp(3), dp(8), 0)
            }

            card.addView(topRow)
            card.addView(tvXLine)
            card.addView(tvYLine)
            llHistoryContainer.addView(card)
        }
    }

    private fun applyRecordToInputs(item: CalcRecord) {
        isProgrammaticEdit = true
        inputs[ParamKey.X0]?.setText(LerpSolver.formatNumber(item.x0))
        inputs[ParamKey.XC]?.setText(LerpSolver.formatNumber(item.xc))
        inputs[ParamKey.X1]?.setText(LerpSolver.formatNumber(item.x1))
        inputs[ParamKey.Y0]?.setText(LerpSolver.formatNumber(item.y0))
        inputs[ParamKey.YC]?.setText(LerpSolver.formatNumber(item.yc))
        inputs[ParamKey.Y1]?.setText(LerpSolver.formatNumber(item.y1))
        isProgrammaticEdit = false

        val solvedEnum = ParamKey.entries.find { it.label == item.solvedKey }
        if (solvedEnum != null) {
            highlightSolvedInput(solvedEnum)
        } else {
            resetInputHighlights()
        }
        showStatus(getString(R.string.status_restored, item.solvedKey), StatusTone.NEUTRAL)
    }
}
