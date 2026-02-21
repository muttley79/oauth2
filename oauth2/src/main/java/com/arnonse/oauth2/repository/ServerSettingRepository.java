package com.arnonse.oauth2.repository;

import com.arnonse.oauth2.entity.ServerSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServerSettingRepository extends JpaRepository<ServerSetting, String> {
}
