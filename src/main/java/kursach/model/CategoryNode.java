package kursach.model;

import java.util.ArrayList;
import java.util.List;

public class CategoryNode {
    private final Category category;
    private final List<CategoryNode> children = new ArrayList<>();

    public CategoryNode(Category category) {
        this.category = category;
    }

    public Category getCategory() {
        return category;
    }

    public List<CategoryNode> getChildren() {
        return children;
    }

    public void addChild(CategoryNode child) {
        children.add(child);
    }
}
