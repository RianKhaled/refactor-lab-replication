protected TableDefinition adjustTableFormat(final TableDefinition table) {
        final List<TextStyle.Builder> styleBuilders = new ArrayList<>();
        for (int i = 0; i < table.columnTextStyles().size(); i++) {
            styleBuilders.add(createColumnStyleBuilder(table, i));
        }
        final int calcWidth = calculateScalableWidth(styleBuilders);
        final int adjustedMaxWidth = calculateAdjustedMaxWidth(styleBuilders);
        if (calcWidth > adjustedMaxWidth) {
            rescaleBuilders(styleBuilders, adjustedMaxWidth * 1.0 / calcWidth);
        }
        return TableDefinition.from(table.caption(), buildStyles(styleBuilders), table.headers(), table.rows());
    }

    private TextStyle.Builder createColumnStyleBuilder(final TableDefinition table, final int i) {
        final TextStyle style = table.columnTextStyles().get(i);
        final TextStyle.Builder builder = TextStyle.builder().setTextStyle(style);
        final String header = table.headers().get(i);
        applyHeaderWidth(style, builder, header);
        applyCellWidths(table, builder, i);
        return builder;
    }

    private void applyHeaderWidth(final TextStyle style, final TextStyle.Builder builder, final String header) {
        if (style.getMaxWidth() < header.length() || style.getMaxWidth() == TextStyle.UNSET_MAX_WIDTH) {
            builder.setMaxWidth(header.length());
        }
        if (style.getMinWidth() < header.length()) {
            builder.setMinWidth(header.length());
        }
    }

    private void applyCellWidths(final TableDefinition table, final TextStyle.Builder builder, final int i) {
        for (final List<String> row : table.rows()) {
            final String cell = row.get(i);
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