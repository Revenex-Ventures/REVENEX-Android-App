package com.example.ui.screens.dashboard

import androidx.compose.runtime.Composable
import com.example.data.repository.ErpDataRepository
import com.example.ui.screens.principal.PrincipalPanelHome
import com.example.ui.theme.LocalPrincipalDark

@Composable
fun PrincipalDashboardScreen(
  repository: ErpDataRepository,
  onNavigateTo: (String) -> Unit,
  onShowAddStudent: () -> Unit,
  onShowAddTeacher: () -> Unit,
  onShowCreateNotice: () -> Unit
) {
  PrincipalPanelHome(
    repository = repository,
    navigate = onNavigateTo,
    dark = LocalPrincipalDark.current
  )
}
