package edu.final_year.webmmobile.ui.session

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import edu.final_year.webmmobile.data.remote.dto.StaffRole

/** The staff member currently operating the till on this device, for this app session. */
data class ActiveStaff(
    val id: String,
    val fullName: String,
    val role: StaffRole
)

/**
 * Holds who's currently "clocked in" at the till, shared across the nav graph.
 * Cleared on logout and whenever "Switch user" is tapped, so the next screen
 * is always the PIN pad.
 */
class StaffSessionViewModel : ViewModel() {

    var active by mutableStateOf<ActiveStaff?>(null)
        private set

    fun signIn(staff: ActiveStaff) {
        active = staff
    }

    fun clear() {
        active = null
    }

    companion object {
        private const val OWNER_ID = "__owner__"

        /** The account owner, authenticated by email/password, always trusted as Admin. */
        fun owner() = ActiveStaff(id = OWNER_ID, fullName = "Owner", role = StaffRole.ADMIN)
    }
}
