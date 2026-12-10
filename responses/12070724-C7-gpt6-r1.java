protected TableDefinition adjustTableFormat(final TableDefinition table) {
        final List<TextStyle.Builder> styleBuilders = createStyleBuilders(table);
        rescaleStyleBuilders(styleBuilders);
        final List<TextStyle> styles = new ArrayList<>();
        styleBuilders.forEach(builder -> styles.add(builder.get()));
        return TableDefinition.from(table.caption(), styles, table.headers(), table.rows());
    }

    private List<TextStyle.Builder> createStyleBuilders(final TableDefinition table) {
        final List<TextStyle.Builder> styleBuilders = new ArrayList<>();
        for (int i = 0; i < table.columnTextStyles().size(); i++) {
            final TextStyle style = table.columnTextStyles().get(i);
            final TextStyle.Builder builder = TextStyle.builder().setTextStyle(style);
            styleBuilders.add(builder);
            adjustColumnWidths(table, i, style, builder);
        }
        return styleBuilders;
    }

    private void adjustColumnWidths(final TableDefinition table, final int column,
            final TextStyle style, final TextStyle.Builder builder) {
        final String header = table.headers().get(column);
        if (style.getMaxWidth() < header.length() || style.getMaxWidth() == TextStyle.UNSET_MAX_WIDTH) {
            builder.setMaxWidth(header.length());
        }
        if (style.getMinWidth() < header.length()) {
            builder.setMinWidth(header.length());
        }
        for (final List<String> row : table.rows()) {
            final String cell = row.get(column);
            if (cell.length() > builder.getMaxWidth()) {
                builder.setMaxWidth(cell.length());
            }
        }
    }

    private void rescaleStyleBuilders(final List<TextStyle.Builder> styleBuilders) {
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
        if (calcWidth > adjustedMaxWidth) {
            resizeScalableStyles(styleBuilders, adjustedMaxWidth * 1.0 / calcWidth);
        }
    }

    private void resizeScalableStyles(final List<TextStyle.Builder> styleBuilders, final double fraction) {
        for (int i = 0; i < styleBuilders.size(); i++) {
            final TextStyle.Builder builder = styleBuilders.get(i);
            if (builder.isScalable()) {
                styleBuilders.set(i, resize(builder, fraction));
            }
        }
    }