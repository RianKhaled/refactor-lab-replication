protected TableDefinition adjustTableFormat(final TableDefinition table) {
        final List<TextStyle.Builder> styleBuilders = createStyleBuilders(table);
        final int calcWidth = calculateScalableWidth(styleBuilders);
        final int adjustedMaxWidth = calculateAdjustedMaxWidth(styleBuilders);
        if (calcWidth > adjustedMaxWidth) {
            rescaleBuilders(styleBuilders, adjustedMaxWidth * 1.0 / calcWidth);
        }
        return TableDefinition.from(table.caption(), buildStyles(styleBuilders), table.headers(), table.rows());
    }

    private List<TextStyle.Builder> createStyleBuilders(final TableDefinition table) {
        final List<TextStyle.Builder> styleBuilders = new ArrayList<>();
        for (int i = 0; i < table.columnTextStyles().size(); i++) {
            final TextStyle style = table.columnTextStyles().get(i);
            final TextStyle.Builder builder = TextStyle.builder().setTextStyle(style);
            styleBuilders.add(builder);
            adjustForHeader(builder, style, table.headers().get(i));
            adjustForCells(builder, table.rows(), i);
        }
        return styleBuilders;
    }

    private void adjustForHeader(final TextStyle.Builder builder, final TextStyle style, final String header) {
        if (style.getMaxWidth() < header.length() || style.getMaxWidth() == TextStyle.UNSET_MAX_WIDTH) {
            builder.setMaxWidth(header.length());
        }
        if (style.getMinWidth() < header.length()) {
            builder.setMinWidth(header.length());
        }
    }

    private void adjustForCells(final TextStyle.Builder builder, final List<List<String>> rows, final int column) {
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

    private void rescaleBuilders(final List<TextStyle.Builder> styleBuilders, final double fraction) {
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