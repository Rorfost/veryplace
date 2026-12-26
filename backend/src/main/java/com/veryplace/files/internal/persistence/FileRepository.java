package com.veryplace.files.internal.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Finds only complete files that are not in the trash. See {@link FileEntity}. */
public interface FileRepository extends JpaRepository<FileEntity, UUID> {}
