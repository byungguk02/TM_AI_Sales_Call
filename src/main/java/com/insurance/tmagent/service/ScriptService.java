package com.insurance.tmagent.service;

import com.insurance.tmagent.domain.Script;
import com.insurance.tmagent.repository.ScriptRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ScriptService {

    private final ScriptRepository scriptRepository;

    public List<Script> findAll() {
        return scriptRepository.findAllByOrderByCategoryAscTitleAsc();
    }

    public List<Script> findEnabled() {
        return scriptRepository.findByEnabledTrueOrderByCategoryAscTitleAsc();
    }

    public Script findById(Long id) {
        return scriptRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("스크립트를 찾을 수 없습니다: " + id));
    }

    @Transactional
    public Script save(Script script) {
        if (script.getId() != null) {
            Script existing = findById(script.getId());
            existing.setTitle(script.getTitle());
            existing.setCategory(script.getCategory());
            existing.setContent(script.getContent());
            existing.setEnabled(script.getEnabled() != null ? script.getEnabled() : true);
            return scriptRepository.save(existing);
        }
        return scriptRepository.save(script);
    }

    @Transactional
    public void delete(Long id) {
        scriptRepository.deleteById(id);
    }
}
