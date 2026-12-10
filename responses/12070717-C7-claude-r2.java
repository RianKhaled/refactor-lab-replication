protected TableDefinition adjustTableFormat(final TableDefinition table) {
        final List<TextStyle.Builder> styleBuilders = createStyleBuilders(table);
        final int[] widths = calculateWidths(styleBuilders);
        final int calcWidth = widths[0];
        final int adjustedMaxWidth = widths[1];
        // rescale if necessary
        if (calcWidth > adjustedMaxWidth) {
            rescaleBuilders(styleBuilders, adjustedMaxWidth * 1.0 / calcWidth);
        }
        return buildTableDefinition(table, styleBuilders);
    }

    private List<TextStyle.Builder> createStyleBuilders(final TableDefinition table) {
        final List<TextStyle.Builder> styleBuilders = new ArrayList<>();
        for (int i = 0; i < table.columnTextStyles().size(); i++) {
            final TextStyle style = table.columnTextStyles().get(i);
            final TextStyle.Builder builder = TextStyle.builder().setTextStyle(style);
            styleBuilders.add(builder);
            final String header = table.headers().get(i);
            fitBuilderToHeader(style, builder, header);
            fitBuilderToCells(table, builder, i);
        }
        return styleBuilders;
    }

    private void fitBuilderToHeader(final TextStyle style, final TextStyle.Builder builder, final String header) {
        if (style.getMaxWidth() < header.length() || style.getMaxWidth() == TextStyle.UNSET_MAX_WIDTH) {
            builder.setMaxWidth(header.length());
        }
        if (style.getMinWidth() < header.length()) {
            builder.setMinWidth(header.length());
        }
    }

    private void fitBuilderToCells(final TableDefinition table, final TextStyle.Builder builder, final int column) {
        for (final List<String> row : table.rows()) {
            final String cell = row.get(column);
            if (cell.length() > builder.getMaxWidth()) {
                builder.setMaxWidth(cell.length());
            }
        }
    }

    private int[] calculateWidths(final List<TextStyle.Builder> styleBuilders) {
        // calculate the total width.
        int calcWidth = 0;
        int adjustedMaxWidth = textStyleBuilder.getMaxWidth();
        for (final TextStyle.Builder builder : styleBuilders) {
            adjustedMaxWidth -= builder.getLeftPad();
            if (builder.isScalable()) {
                calcWidth += builder.getMaxWidth();
            } else {
                adjustedMaxWidth -= builder.getMaxWidth();
            }
        }
        return new int[] {calcWidth, adjustedMaxWidth};
    }

    private void rescaleBuilders(final List<TextStyle.Builder> styleBuilders, final double fraction) {
        for (int i = 0; i < styleBuilders.size(); i++) {
            final TextStyle.Builder builder = styleBuilders.get(i);
            if (builder.isScalable()) {
                // resize and remove the padding from the maxWidth calculation.
                styleBuilders.set(i, resize(builder, fraction));
            }
        }
    }

    private TableDefinition buildTableDefinition(final TableDefinition table, final List<TextStyle.Builder> styleBuilders) {
        // regenerate the styles
        final List<TextStyle> styles = new ArrayList<>();
        // adjust by removing the padding as it was not accounted for above.
        styleBuilders.forEach(builder -> styles.add(builder.get()));
        return TableDefinition.from(table.caption(), styles, table.headers(), table.rows());
    }