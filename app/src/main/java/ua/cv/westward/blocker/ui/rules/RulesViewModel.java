package ua.cv.westward.blocker.ui.rules;

import static ua.cv.westward.blocker.AppConstants.SORT_BY_DATE;
import static ua.cv.westward.blocker.AppConstants.SORT_BY_NUMBER;
import static ua.cv.westward.blocker.persistence.settings.Metadata.RULES_SORT_ORDER;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import org.apache.commons.lang3.StringUtils;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.RuleEntity;
import ua.cv.westward.blocker.model.ui.UIEvent;
import ua.cv.westward.blocker.persistence.repository.RuleRepository;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.utils.RxUtils;

@HiltViewModel
public class RulesViewModel extends BaseViewModel<RulesState, RulesState.Builder> {

    private final RuleRepository repository;
    private final Settings settings;

    @Inject
    public RulesViewModel( @NonNull RuleRepository repository, @NonNull Settings settings ) {
        this.repository = repository;
        this.settings = settings;
    }

    @Override
    protected RulesState.Builder buildInitialState() {
        return new RulesState.Builder()
            .sortOrder( settings.getString( RULES_SORT_ORDER ) );
    }

    @NonNull
    @Override
    protected String getTag() {
        return "Rules";
    }

    public LiveData<List<RuleEntity>> getRules( int type ) {
        final LiveData<String> sortOrder = Transformations.distinctUntilChanged(
            Transformations.map( getUIState(), state -> state.sortOrder )
        );
        return Transformations.switchMap( sortOrder, order -> repository.getRules( type, order ) );
    }

    @Override
    protected Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        if( id == R.id.action_add_number ) {
            final RuleEntity rule = uiEvent.getPayload( RuleEntity.class );
            //noinspection DataFlowIssue
            return repository.addRule( rule )
                .compose( RxUtils.applyCompletableSchedulers() )
                .doOnComplete( () -> setState( stateBuilder()
                    .popupMessage( makePopupMessage( rule.type == RuleEntity.TYPE_BLACKLIST ? R.string.number_blocked : R.string.number_whitelisted, rule.phoneNumber ))
                    .build() ));
        }
        else if( id == R.id.action_delete_number ) {
            final RuleEntity rule = uiEvent.getPayload( RuleEntity.class );
            //noinspection DataFlowIssue
            return repository.deleteRule( rule )
                .compose( RxUtils.applyCompletableSchedulers() )
                .doOnComplete( () -> setState( stateBuilder()
                    .popupMessage( makePopupMessage( R.string.number_removed, rule.phoneNumber )
                        .setActionText( getString( R.string.undo ) )
                        .setActionCallback( () -> post( R.id.action_undelete_number, rule )))
                    .build() ));
        }
        else if( id == R.id.action_update_number ) {
            final RuleEntity rule = uiEvent.getPayload( RuleEntity.class );
            return repository.updateRule( rule )
                .compose( RxUtils.applyCompletableSchedulers() )
                .doOnComplete( () -> setState( stateBuilder()
                    .popupMessage( makePopupMessage( R.string.rules_updated ))
                    .build() ));
        }
        else if( id == R.id.action_undelete_number ) {
            final RuleEntity rule = uiEvent.getPayload( RuleEntity.class );
            return repository.addRule( rule )
                .compose( RxUtils.applyCompletableSchedulers() );
        }
        else if( id == R.id.action_sort_by_date ) {
            return Completable.fromAction( () -> {
                if( !StringUtils.equals( SORT_BY_DATE, getUIStateValue().sortOrder )) {
                    settings.setString( RULES_SORT_ORDER, SORT_BY_DATE );
                    setState( stateBuilder()
                        .sortOrder( SORT_BY_DATE )
                        .build() );
                }
            });
        }
        else if( id == R.id.action_sort_by_number ) {
            return Completable.fromAction( () -> {
               if( !StringUtils.equals( SORT_BY_NUMBER, getUIStateValue().sortOrder )) {
                   settings.setString( RULES_SORT_ORDER, SORT_BY_NUMBER );
                   setState( stateBuilder()
                       .sortOrder( SORT_BY_NUMBER )
                       .build() );
               }
            });
        }
        return Completable.complete();
    }
}
