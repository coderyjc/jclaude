package org.jclaude.tool;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@AllArgsConstructor
public class TodoItem {

    private String content;

    private String status;

}
