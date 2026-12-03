package net.lghast.jiagu.common.system.data;

import net.lghast.jiagu.character.CharacterInfo;
import net.lghast.jiagu.character.JsonCharacterLoader;
import net.lghast.jiagu.character.JsonCounterpartLoader;
import net.lghast.jiagu.idiom.IdiomRegistry;
import net.lghast.jiagu.idiom.JsonIdiomLoader;
import net.lghast.jiagu.lzh.JsonLzhLoader;
import net.lghast.jiagu.lzh.JsonReceiverLoader;
import net.lghast.jiagu.lzh.LzhMappings;

public final class JiaguDataReloader {
    private JiaguDataReloader() {
    }

    public static void reloadFromSource() {
        CharacterInfo.applyData(
                JsonCharacterLoader.loadAll(JiaguDataSource.files(JiaguDataSource.CHARACTER)),
                JsonCounterpartLoader.loadAll(JiaguDataSource.files(JiaguDataSource.COUNTERPART)));

        IdiomRegistry.applyData(JsonIdiomLoader.loadAll(JiaguDataSource.files(JiaguDataSource.IDIOM)));

        LzhMappings.applyData(
                JsonLzhLoader.loadAll(JiaguDataSource.files(JiaguDataSource.LZH)),
                JsonReceiverLoader.loadAll(JiaguDataSource.files(JiaguDataSource.RECEIVER)));

        CharacterInfo.reloadFromConfig();
        JiaguDataSource.invalidate();
    }
}
