package com.treasury.model;

import com.treasury.enums.CommandType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "processed_commands")
@Getter
@Setter
public class ProcessedCommand {
    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "command_id", length = 36)
    private UUID commandId;

    @Enumerated(EnumType.STRING)
    @Column(name = "command_type", nullable = false, length = 50)
    private CommandType commandType;

    @Column(name = "loan_id", nullable = false)
    private Long loanId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String result;

    @Generated(event = EventType.INSERT)
    @Column(name = "processed_at", nullable = false, insertable = false, updatable = false)
    private Instant processedAt;
}
