package org.cytoscape.network.merge.internal.conflict;

import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.cytoscape.model.CyColumn;
import org.cytoscape.model.CyNode;
import org.cytoscape.model.CyRow;
import org.cytoscape.model.CyTable;
import org.junit.Test;

public class AttributeConflictTest {

	private final CyNode from = mock(CyNode.class);
	private final CyNode to = mock(CyNode.class);
	private final CyRow fromRow = row();
	private final CyRow toRow = row();

	private final AttributeConflictCollector collector = new AttributeConflictCollectorImpl();
	private final AttributeConflictManager manager = new AttributeConflictManager(collector,
			Collections.singletonList(new DefaultAttributeConflictHandler()));

	@Test
	public void testSeveralColumnsOfOneNode() {
		addConflict("description", String.class, "b", "a");
		addConflict("pathway", String.class, "d", "c");
		addConflict("source", String.class, "f", "e");

		manager.handleConflicts();

		verify(toRow).set("description", "a;b");
		verify(toRow).set("pathway", "c;d");
		verify(toRow).set("source", "e;f");
		assertTrue(collector.getMapToGOAttr().isEmpty());
	}

	/** For example Entrez IDs that were imported as Integer in one network and as String in the other. */
	@Test
	public void testNumbersIntoStringColumn() {
		addConflict("id", Integer.class, 7157, "P04637");

		manager.handleConflicts();

		verify(toRow).set("id", "7157;P04637");
	}

	/** Adds a conflict between a value in a column of the given type and the value in the merged String column. */
	private void addConflict(String name, Class<?> fromType, Object fromValue, String toValue) {
		when(fromRow.getRaw(name)).thenReturn(fromValue);
		when(toRow.getRaw(name)).thenReturn(toValue);
		collector.addConflict(from, column(fromRow, name, fromType), to, column(toRow, name, String.class));
	}

	/** Like the rows in Cytoscape, it throws a ClassCastException if the value has another type. */
	private static CyRow row() {
		CyRow row = mock(CyRow.class);
		when(row.get(anyString(), any())).thenAnswer(call -> {
			Class<?> type = call.getArgument(1);
			return type.cast(row.getRaw(call.getArgument(0)));
		});
		return row;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static CyColumn column(CyRow row, String name, Class type) {
		CyTable table = mock(CyTable.class);
		when(table.getRow(any())).thenReturn(row);
		CyColumn column = mock(CyColumn.class);
		when(column.getName()).thenReturn(name);
		when(column.getType()).thenReturn(type);
		when(column.getTable()).thenReturn(table);
		return column;
	}
}
