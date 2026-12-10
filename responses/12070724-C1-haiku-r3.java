<A extends Appendable> A appendOptions(final A sb, final int width, final Options options, final int leftPad, final int descPad) throws IOException {
        final String lpad = createPadding(leftPad);
        final String dpad = createPadding(descPad);
        final int maxSince = showSince ? determineMaxSinceLength(options) + leftPad : 0;
        final List<Option> optList = sortedHelpOptions(options);
        final List<StringBuilder> prefixList = new ArrayList<>();
        int max = 0;
        for (final Option option : optList) {
            final StringBuilder optBuf = createOptionPrefix(option, lpad);
            prefixList.add(optBuf);
            max = Math.max(optBuf.length() + maxSince, max);
        }
        final int nextLineTabStop = max + descPad;
        if (showSince) {
            appendOptionsHeader(sb, width, nextLineTabStop, max, maxSince, leftPad, lpad);
        }
        appendOptionRows(sb, width, optList, prefixList, max, maxSince, lpad, dpad, nextLineTabStop);
        return sb;
    }

    private List<Option> sortedHelpOptions(final Options options) {
        final List<Option> optList = options.helpOptions();
        if (getOptionComparator() != null) {
            Collections.sort(optList, getOptionComparator());
        }
        return optList;
    }

    private StringBuilder createOptionPrefix(final Option option, final String lpad) {
        final StringBuilder optBuf = new StringBuilder();
        if (option.getOpt() == null) {
            optBuf.append(lpad).append("   ").append(getLongOptPrefix()).append(option.getLongOpt());
        } else {
            optBuf.append(lpad).append(getOptPrefix()).append(option.getOpt());
            if (option.hasLongOpt()) {
                optBuf.append(',').append(getLongOptPrefix()).append(option.getLongOpt());
            }
        }
        if (option.hasArg()) {
            appendOptionArgument(optBuf, option);
        }
        return optBuf;
    }

    private void appendOptionArgument(final StringBuilder optBuf, final Option option) {
        final String argName = option.getArgName();
        if (argName != null && argName.isEmpty()) {
            optBuf.append(' ');
        } else {
            optBuf.append(option.hasLongOpt() ? longOptSeparator : " ");
            optBuf.append("<").append(argName != null ? option.getArgName() : getArgName()).append(">");
        }
    }

    private <A extends Appendable> void appendOptionsHeader(final A sb, final int width, final int nextLineTabStop, final int max, final int maxSince,
            final int leftPad, final String lpad) throws IOException {
        final StringBuilder optHeader = new StringBuilder(HEADER_OPTIONS).append(createPadding(max - maxSince - HEADER_OPTIONS.length() + leftPad))
                .append(HEADER_SINCE);
        optHeader.append(createPadding(max - optHeader.length())).append(lpad).append(HEADER_DESCRIPTION);
        appendWrappedText(sb, width, nextLineTabStop, optHeader.toString());
        sb.append(getNewLine());
    }

    private <A extends Appendable> void appendOptionRows(final A sb, final int width, final List<Option> optList, final List<StringBuilder> prefixList,
            final int max, final int maxSince, final String lpad, final String dpad, final int nextLineTabStop) throws IOException {
        int x = 0;
        for (final Iterator<Option> it = optList.iterator(); it.hasNext();) {
            final Option option = it.next();
            final StringBuilder optBuf = new StringBuilder(prefixList.get(x++).toString());
            padOptionPrefix(optBuf, option, max, maxSince, lpad);
            optBuf.append(dpad);
            appendOptionDescription(optBuf, option);
            appendWrappedText(sb, width, nextLineTabStop, optBuf.toString());
            if (it.hasNext()) {
                sb.append(getNewLine());
            }
        }
    }

    private void padOptionPrefix(final StringBuilder optBuf, final Option option, final int max, final int maxSince, final String lpad) {
        if (optBuf.length() < max) {
            optBuf.append(createPadding(max - maxSince - optBuf.length()));
            if (showSince) {
                optBuf.append(lpad).append(option.getSince() == null ? OptionFormatter.DEFAULT_OPT_PREFIX : option.getSince());
            }
            optBuf.append(createPadding(max - optBuf.length()));
        }
    }

    private void appendOptionDescription(final StringBuilder optBuf, final Option option) {
        if (deprecatedFormatFunction != null && option.isDeprecated()) {
            optBuf.append(deprecatedFormatFunction.apply(option).trim());
        } else if (option.getDescription() != null) {
            optBuf.append(option.getDescription());
        }
    }