package org.jclaude.core;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TextBlock extends ContentBlock{
    private String text;

    public TextBlock() {
        super("text");
    }

    public TextBlock(String text) {
        super("text");
        this.text = text;
    }
}
