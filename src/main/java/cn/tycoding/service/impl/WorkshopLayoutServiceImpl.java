package cn.tycoding.service.impl;

import cn.tycoding.entity.WorkshopLayout;
import cn.tycoding.mapper.WorkshopLayoutMapper;
import cn.tycoding.service.WorkshopLayoutService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WorkshopLayoutServiceImpl implements WorkshopLayoutService {

    @Autowired
    private WorkshopLayoutMapper workshopLayoutMapper;

    @Override
    public int addWorkshopLayout(WorkshopLayout layout) {
        layout.setStatus(1); // 1-启用
        return workshopLayoutMapper.insert(layout);
    }

    @Override
    public WorkshopLayout getWorkshopLayoutById(Long id) {
        return workshopLayoutMapper.selectById(id);
    }

    @Override
    public WorkshopLayout getWorkshopLayoutByWorkshopName(String workshopName) {
        return workshopLayoutMapper.selectByWorkshopName(workshopName);
    }

    @Override
    public int updateWorkshopLayout(WorkshopLayout layout) {
        return workshopLayoutMapper.update(layout);
    }

    @Override
    public int updateWorkshopLayoutStatus(Long id, Integer status) {
        return workshopLayoutMapper.updateStatus(id, status);
    }

    @Override
    public int deleteWorkshopLayout(Long id) {
        return workshopLayoutMapper.delete(id);
    }

    @Override
    public List<WorkshopLayout> getAllWorkshopLayouts() {
        return workshopLayoutMapper.selectAll();
    }

    @Override
    public List<WorkshopLayout> getWorkshopLayoutsByStatus(Integer status) {
        return workshopLayoutMapper.selectByStatus(status);
    }
}