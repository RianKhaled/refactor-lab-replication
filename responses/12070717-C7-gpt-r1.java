protected TableDefinition adjustTableFormat(final TableDefinition table) {
        final List<TextStyle.Builder> styleBuilders = new ArrayList<>();
        for (int i = 0; i < table.columnTextStyles().size(); i++) {
            styleBuilders.add(createColumnStyleBuilder(table, i));
        }
        fitColumnsToWidth(styleBuilders, textStyleBuilder.getMaxWidth());
        final List<TextStyle> styles = new ArrayList<>();
        styleBuilders.forEach(builder -> styles.add(builder.get()));
        return TableDefinition.from(table.caption(), styles, table.headers(), table.rows());
    }

    private TextStyle.Builder createColumnStyleBuilder(final TableDefinition table, final int column) {
        final TextStyle style = table.columnTextStyles().get(column);
        final TextStyle.Builder builder = TextStyle.builder().setTextStyle(style);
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
        return builder;
    }

    private void fitColumnsToWidth(final List<TextStyle.Builder> styleBuilders, final int maxWidth) {
        int scalableWidth = 0;
        int availableWidth = maxWidth;
        for (final TextStyle.Builder builder : styleBuilders) {
            availableWidth -= builder.getLeftPad();
            if (builder.isScalable()) {
                scalableWidth += builder.getMaxWidth();
            } else {
                availableWidth -= builder.getMaxWidth();
            }
        }
        if (scalableWidth > availableWidth) {
            resizeScalableColumns(styleBuilders, availableWidth * 1.0 / scalableWidth);
        }
    }

    private void resizeScalableColumns(final List<TextStyle.Builder> styleBuilders, final double fraction) {
        for (int i = 0; i < styleBuilders.size(); i++) {
            final TextStyle.Builder builder = styleBuilders.get(i);
            if (builder.isScalable()) {
                styleBuilders.set(i, resize(builder, fraction));
            }
        }
    }