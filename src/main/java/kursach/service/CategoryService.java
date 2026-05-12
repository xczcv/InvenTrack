package kursach.service;

import kursach.model.Category;
import kursach.model.CategoryNode;
import kursach.repository.CategoryRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CategoryService {
    private final CategoryRepository categoryRepository;
    private final ValidationService validationService;

    public CategoryService() {
        this.categoryRepository = new CategoryRepository();
        this.validationService = new ValidationService();
    }

    public Category create(Category category) {
        validationService.validateCategory(category);
        validateParent(category.getParentId(), null);
        return categoryRepository.create(category);
    }

    public Category update(Category category) {
        validationService.validateCategory(category);
        if (category == null || category.getId() == null || categoryRepository.findById(category.getId()) == null) {
            throw new ValidationException("Категорія не знайдена");
        }
        validateParent(category.getParentId(), category.getId());
        return categoryRepository.update(category);
    }

    public Category findById(long id) {
        Category category = categoryRepository.findById(id);
        if (category == null) {
            throw new ValidationException("Категорія не знайдена");
        }
        return category;
    }

    public List<Category> findAll() {
        return categoryRepository.findAll();
    }

    public boolean deleteById(long id) {
        if (categoryRepository.hasLinkedAssets(id)) {
            throw new ValidationException("Категорія використовується в записах майна");
        }
        if (categoryRepository.hasChildCategories(id)) {
            throw new ValidationException("Категорія має дочірні елементи");
        }
        return categoryRepository.deleteById(id);
    }

    public List<CategoryNode> getCategoryTree() {
        List<Category> categories = categoryRepository.findAll();
        Map<Long, CategoryNode> nodes = new LinkedHashMap<>();
        List<CategoryNode> roots = new ArrayList<>();

        for (Category category : categories) {
            nodes.put(category.getId(), new CategoryNode(category));
        }
        for (Category category : categories) {
            CategoryNode node = nodes.get(category.getId());
            if (category.getParentId() == null) {
                roots.add(node);
            } else {
                CategoryNode parentNode = nodes.get(category.getParentId());
                if (parentNode != null) {
                    parentNode.addChild(node);
                } else {
                    roots.add(node);
                }
            }
        }
        return roots;
    }

    private void validateParent(Long parentId, Long currentId) {
        if (parentId == null) {
            return;
        }
        if (currentId != null && currentId.equals(parentId)) {
            throw new ValidationException("Некоректна батьківська категорія");
        }
        if (categoryRepository.findById(parentId) == null) {
            throw new ValidationException("Батьківська категорія не знайдена");
        }
    }
}
