package com.open.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.open.entity.PO.ProjectType;
import com.open.mapper.ProjectTypeMapper;
import com.open.service.ProjectTypeService;
import org.springframework.stereotype.Service;

@Service
public class ProjectTypeImpl extends ServiceImpl<ProjectTypeMapper, ProjectType> implements ProjectTypeService {
}
