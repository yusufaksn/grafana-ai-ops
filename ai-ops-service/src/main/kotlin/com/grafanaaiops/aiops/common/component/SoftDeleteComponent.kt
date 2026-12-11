package com.grafanaaiops.aiops.common.component

import com.grafanaaiops.aiops.common.model.BaseModel
import org.springframework.data.domain.AuditorAware
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.UUID

@Component
class SoftDeleteComponent(
    private val auditorAware: AuditorAware<UUID>
) {

    fun delete(model: BaseModel) {
        model.deletedAt = Instant.now()
        model.deletedBy = auditorAware.currentAuditor.orElse(null)
    }
}