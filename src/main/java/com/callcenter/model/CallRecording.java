package com.callcenter.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "grabaciones_llamada")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CallRecording {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "llamada_id", unique = true, nullable = false)
    private Call call;

    @Column(name = "ruta_archivo", nullable = false, length = 255)
    private String filePath;

    @Column(name = "tamano_archivo")
    private Long fileSize;

    @Column(name = "duracion")
    private Integer duration;

    @Column(name = "formato", length = 10)
    private String format;

    @Column(name = "tasa_muestreo")
    private Integer sampleRate;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
