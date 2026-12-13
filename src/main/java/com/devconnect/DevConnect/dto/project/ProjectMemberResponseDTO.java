package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.MemberRole;
import java.time.LocalDateTime;

public record ProjectMemberResponseDTO(
        Long developerId, String name, MemberRole memberRole, LocalDateTime joinedAt) {
}
