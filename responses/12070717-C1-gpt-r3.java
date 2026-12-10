<A extends Appendable> A appendOptions(final A sb, final int width, final Options options, final int leftPad, final int descPad) throws IOException {
        final String lpad = createPadding(leftPad);
        final String dpad = createPadding(descPad);
        final int maxSince = showSince ? determineMaxSinceLength(options) + leftPad : 0;
        final List<StringBuilder> prefixList = new ArrayList<>();
        final List<Option> optList = options.helpOptions();
        if (getOptionComparator() != null) {
            Collections.sort(optList, getOptionComparator());
        }

        int max = 0;
        for (final Option option : optList) {
            final StringBuilder prefix = buildOptionPrefix(option, lpad);
            prefixList.add(prefix);
            max = Math.max(prefix.length() + maxSince, max);
        }

        final int nextLineTabStop = max + descPad;
        if (showSince) {
            final String header = buildOptionsHeader(max, maxSince, leftPad, lpad);
            appendWrappedText(sb, width, nextLineTabStop, header);
            sb.append(getNewLine());
        }

        int x = 0;
        for (final Iterator<Option> it = optList.iterator(); it.hasNext();) {
            final Option option = it.next();
            final StringBuilder optBuf = new StringBuilder(prefixList.get(x++).toString());
            alignOptionPrefix(optBuf, option, max, maxSince, lpad);
            optBuf.append(dpad);
            appendOptionDescription(optBuf, option);
            appendWrappedText(sb, width, nextLineTabStop, optBuf.toString());
            if (it.hasNext()) {
                sb.append(getNewLine());
            }
        }
        return sb;
    }

    private StringBuilder buildOptionPrefix(final Option option, final String lpad) {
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

    private String buildOptionsHeader(final int max, final int maxSince, final int leftPad, final String lpad) {
        final StringBuilder header = new StringBuilder(HEADER_OPTIONS).append(createPadding(max - maxSince - HEADER_OPTIONS.length() + leftPad))
                .append(HEADER_SINCE);
        header.append(createPadding(max - header.length())).append(lpad).append(HEADER_DESCRIPTION);
        return header.toString();
    }

    private void alignOptionPrefix(final StringBuilder optBuf, final Option option, final int max, final int maxSince, final String lpad) {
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