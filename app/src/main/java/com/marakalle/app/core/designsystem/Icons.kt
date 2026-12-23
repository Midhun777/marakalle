package com.marakalle.app.core.designsystem

import androidx.annotation.DrawableRes
import com.marakalle.app.R

object MarakalleIcons {
    @DrawableRes val Home = R.drawable.ic_home
    @DrawableRes val Bell = R.drawable.ic_bell
    @DrawableRes val BellOff = R.drawable.ic_bell_off
    @DrawableRes val Tasks = R.drawable.ic_tasks
    @DrawableRes val Settings = R.drawable.ic_settings
    @DrawableRes val Calendar = R.drawable.ic_calendar
    @DrawableRes val Clock = R.drawable.ic_clock
    @DrawableRes val Sound = R.drawable.ic_sound
    @DrawableRes val Search = R.drawable.ic_search
    @DrawableRes val Add = R.drawable.ic_add
    @DrawableRes val Minus = R.drawable.ic_minus
    @DrawableRes val Edit = R.drawable.ic_edit
    @DrawableRes val Delete = R.drawable.ic_delete
    @DrawableRes val Check = R.drawable.ic_check
    @DrawableRes val CheckCircle = R.drawable.ic_check_circle
    @DrawableRes val Snooze = R.drawable.ic_snooze
    @DrawableRes val Repeat = R.drawable.ic_repeat
    @DrawableRes val Flag = R.drawable.ic_flag
    @DrawableRes val Tag = R.drawable.ic_tag
    @DrawableRes val Health = R.drawable.ic_health
    @DrawableRes val Study = R.drawable.ic_study
    @DrawableRes val Work = R.drawable.ic_work
    @DrawableRes val Personal = R.drawable.ic_personal
    @DrawableRes val Shopping = R.drawable.ic_shopping
    @DrawableRes val Family = R.drawable.ic_family
    @DrawableRes val Finance = R.drawable.ic_finance
    @DrawableRes val MoreVert = R.drawable.ic_more_vert
    @DrawableRes val ArrowBack = R.drawable.ic_arrow_back
    @DrawableRes val ChevronLeft = R.drawable.ic_chevron_left
    @DrawableRes val ChevronRight = R.drawable.ic_chevron_right
    @DrawableRes val Close = R.drawable.ic_close
    @DrawableRes val Pause = R.drawable.ic_pause
    @DrawableRes val Play = R.drawable.ic_play
    @DrawableRes val Stop = R.drawable.ic_stop
    @DrawableRes val Sun = R.drawable.ic_sun
    @DrawableRes val Moon = R.drawable.ic_moon
    @DrawableRes val Palette = R.drawable.ic_palette
    @DrawableRes val ShieldAlert = R.drawable.ic_shield_alert
    @DrawableRes val Refresh = R.drawable.ic_refresh
    @DrawableRes val Sparkle = R.drawable.ic_sparkle
    @DrawableRes val Battery = R.drawable.ic_battery
    @DrawableRes val Info = R.drawable.ic_info
    @DrawableRes val Music = R.drawable.ic_music
    @DrawableRes val Vibrate = R.drawable.ic_vibrate
    @DrawableRes val Star = R.drawable.ic_star
    @DrawableRes val History = R.drawable.ic_history
    @DrawableRes val Chart = R.drawable.ic_chart
    @DrawableRes val Bank = R.drawable.ic_bank
    @DrawableRes val Card = R.drawable.ic_card
    @DrawableRes val Cash = R.drawable.ic_cash
    @DrawableRes val Savings = R.drawable.ic_savings
    @DrawableRes val Food = R.drawable.ic_food
    @DrawableRes val Transport = R.drawable.ic_transport
    @DrawableRes val Bills = R.drawable.ic_bills
    @DrawableRes val Transfer = R.drawable.ic_transfer
    @DrawableRes val Heart = R.drawable.ic_heart
    @DrawableRes val Download = R.drawable.ic_download
    @DrawableRes val Upload = R.drawable.ic_upload
    @DrawableRes val Skip = R.drawable.ic_skip
    @DrawableRes val Streak = R.drawable.ic_streak

    @DrawableRes
    fun forCategory(key: String?): Int = when (key) {
        "health" -> Health
        "study" -> Study
        "work" -> Work
        "personal" -> Personal
        "shopping" -> Shopping
        "family" -> Family
        "finance" -> Finance
        "cash" -> Cash
        "bank" -> Bank
        "card" -> Card
        "savings" -> Savings
        "food" -> Food
        "transport" -> Transport
        "bills" -> Bills
        "home" -> Home
        "star" -> Star
        "heart" -> Heart
        "chart" -> Chart
        else -> Tag
    }
}
