protected TableDefinition adjustTableFormat(final TableDefinition table) {
        final List<TextStyle.Builder> styleBuilders = createStyleBuilders(table);
        final int calcWidth = calculateScalableWidth(styleBuilders);
        final int adjustedMaxWidth = calculateAdjustedMaxWidth(styleBuilders);
        if (calcWidth > adjustedMaxWidth) {
            rescaleStyleBuilders(styleBuilders, adjustedMaxWidth * 1.0 / calcWidth);
        }
        return TableDefinition.from(table.caption(), buildStyles(styleBuilders), table.headers(), table.rows());
    }

    private List<TextStyle.Builder> createStyleBuilders(final TableDefinition table) {
        final List<TextStyle.Builder> styleBuilders = new ArrayList<>();
        for (int i = 0; i < table.columnTextStyles().size(); i++) {
            styleBuilders.add(createColumnStyleBuilder(table, i));
        }
        return styleBuilders;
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
        widenToFitCells(builder, table.rows(), column);
        return builder;
    }

    private void widenToFitCells(final TextStyle.Builder builder, final List<List<String>> rows, final int column) {
        for (final List<String> row : rows) {
            final String cell = row.get(column);
            if (cell.length() > builder.getMaxWidth()) {
                builder.setMaxWidth(cell.length());
            }
        }
    }

    private int calculateScalableWidth(final List<TextStyle.Builder> styleBuilders) {
        int calcWidth = 0;
        for (final TextStyle.Builder builder : styleBuilders) {
            if (builder.isScalable()) {
                calcWidth += builder.getMaxWidth();
            }
        }
        return calcWidth;
    }

    private int calculateAdjustedMaxWidth(final List<TextStyle.Builder> styleBuilders) {
        int adjustedMaxWidth = textStyleBuilder.getMaxWidth();
        for (final TextStyle.Builder builder : styleBuilders) {
            adjustedMaxWidth -= builder.getLeftPad();
            if (!builder.isScalable()) {
                adjustedMaxWidth -= builder.getMaxWidth();
            }
        }
        return adjustedMaxWidth;
    }

    private void rescaleStyleBuilders(final List<TextStyle.Builder> styleBuilders, final double fraction) {
        for (int i = 0; i < styleBuilders.size(); i++) {
            final TextStyle.Builder builder = styleBuilders.get(i);
            if (builder.isScalable()) {
                styleBuilders.set(i, resize(builder, fraction));
            }
        }
    }

    private List<TextStyle> buildStyles(final List<TextStyle.Builder> styleBuilders) {
        final List<TextStyle> styles = new ArrayList<>();
        styleBuilders.forEach(builder -> styles.add(builder.get()));
        return styles;
    }